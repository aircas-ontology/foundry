package com.aircas.ptr.foundry.ontology.service.parser;

import com.aircas.ptr.foundry.common.constant.FunctionParamTypeEnum;
import com.aircas.ptr.foundry.ontology.model.dto.ScriptParseOutcome;
import com.aircas.ptr.foundry.ontology.model.dto.ScriptParsedParam;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionLanguageEnum;
import com.aircas.ptr.foundry.ontology.model.enums.FunctionParamCategoryEnum;
import com.aircas.ptr.foundry.ontology.model.enums.ScriptParseStatus;
import com.aircas.ptr.foundry.ontology.utils.ScriptParamTypeMapper;
import groovy.lang.GroovyClassLoader;
import lombok.extern.slf4j.Slf4j;
import org.codehaus.groovy.ast.AnnotationNode;
import org.codehaus.groovy.ast.ClassNode;
import org.codehaus.groovy.ast.GenericsType;
import org.codehaus.groovy.ast.MethodNode;
import org.codehaus.groovy.ast.ModuleNode;
import org.codehaus.groovy.ast.Parameter;
import org.codehaus.groovy.ast.expr.ConstantExpression;
import org.codehaus.groovy.ast.expr.Expression;
import org.codehaus.groovy.ast.expr.MapEntryExpression;
import org.codehaus.groovy.ast.expr.MapExpression;
import org.codehaus.groovy.ast.expr.VariableExpression;
import org.codehaus.groovy.ast.expr.PropertyExpression;
import org.codehaus.groovy.ast.stmt.BlockStatement;
import org.codehaus.groovy.ast.stmt.ExpressionStatement;
import org.codehaus.groovy.ast.stmt.ReturnStatement;
import org.codehaus.groovy.ast.stmt.Statement;
import org.codehaus.groovy.classgen.GeneratorContext;
import org.codehaus.groovy.control.CompilationFailedException;
import org.codehaus.groovy.control.CompilationUnit;
import org.codehaus.groovy.control.CompilerConfiguration;
import org.codehaus.groovy.control.Phases;
import org.codehaus.groovy.control.SourceUnit;
import org.codehaus.groovy.ast.ClassCodeVisitorSupport;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Groovy 脚本参数解析器（主应用进程内，AST 静态解析，不执行脚本）。
 * <p>
 * 解析口径：
 * <ol>
 *   <li>可靠层：handle 形参/返回值若声明为脚本内自定义类（如 {@code ExecuteOutput handle(ExecuteInput i)}），
 *       展开该类的字段作为入参/出参；</li>
 *   <li>工程内类层：类型是脚本 {@code import} 进来的工程类（如 {@code FunctionResultVO}）时，
 *       按 import（显式优先、再通配包）补全全限定名后反射展开其字段，得到 object 下一级的结构；</li>
 *   <li>标量层：形参为基本类型时直接落一个入参；</li>
 *   <li>启发层：handle 形参为无类型 Object（新契约 {@code def handle(input)}）时，
 *       扫描函数体收集 {@code input.xxx} 成员访问作为入参、{@code return [...]} map 字面量键作为出参。</li>
 * </ol>
 * 编译只到 CONVERSION 阶段（仅建 AST、不生成字节码、不执行），用完即关 ClassLoader 避免 Metaspace 堆积；
 * 工程内类的补全与反射展开统一委托给 {@link ProjectClassExpander}（与 Java 解析器共用一套口径）。
 */
@Slf4j
@Component
public class GroovyScriptParamParser implements ScriptParamParser {

    private static final Set<String> COLLECTION_LIKE = Set.of(
            "list", "set", "collection", "iterable", "arraylist", "linkedlist", "hashset",
            "java.util.list", "java.util.set", "java.util.collection");

    @Override
    public Set<FunctionLanguageEnum> supports() {
        return Set.of(FunctionLanguageEnum.GROOVY);
    }

    @Override
    public ScriptParseOutcome parse(FunctionLanguageEnum language, String code) {
        CompilerConfiguration config = new CompilerConfiguration();
        config.setSourceEncoding(StandardCharsets.UTF_8.name());
        GroovyClassLoader loader = new GroovyClassLoader(getClass().getClassLoader(), config);
        try {
            CompilationUnit cu = new CompilationUnit(config, (java.security.CodeSource) null, loader);
            SourceUnit su = cu.addSource("GroovyParse_" + UUID.randomUUID() + ".groovy", code);
            cu.compile(Phases.CONVERSION);
            return extract(su.getAST(), code);
        } catch (CompilationFailedException e) {
            log.warn("Groovy 脚本 AST 解析失败（语法错误）：{}", e.getMessage());
            return ScriptParseOutcome.of(ScriptParseStatus.SYNTAX_ERROR, e.getMessage());
        } catch (StackOverflowError e) {
            log.warn("Groovy 脚本 AST 解析递归过深：{}", e.getMessage());
            return ScriptParseOutcome.of(ScriptParseStatus.PARSE_EXCEPTION, "脚本结构过深，无法静态解析");
        } catch (Exception e) {
            log.warn("Groovy 脚本 AST 解析异常：{}", e.getMessage(), e);
            return ScriptParseOutcome.of(ScriptParseStatus.PARSE_EXCEPTION, e.getMessage());
        } finally {
            closeQuietly(loader);
        }
    }

    private ScriptParseOutcome extract(ModuleNode module, String code) {
        List<ScriptParsedParam> result = new ArrayList<>();
        Map<String, ClassNode> classByName = new LinkedHashMap<>();
        for (ClassNode cn : module.getClasses()) {
            classByName.put(cn.getName(), cn);
            classByName.put(simpleName(cn.getName()), cn);
        }
        ParseContext ctx = new ParseContext(classByName, code);
        MethodNode handle = findHandleMethod(module, classByName);
        if (handle == null) {
            return ScriptParseOutcome.of(ScriptParseStatus.NO_HANDLE, "脚本未定义 handle 入口方法");
        }
        collectInputs(handle, ctx, result);
        collectOutputs(handle, ctx, result);
        return ScriptParseOutcome.ok(result);
    }

    /**
     * 解析上下文：脚本内定义的类（AST）+ 工程内类展开器（import 补全 + 反射展开）。
     */
    private static final class ParseContext {
        private final Map<String, ClassNode> classByName;
        private final ProjectClassExpander expander;

        private ParseContext(Map<String, ClassNode> classByName, String code) {
            this.classByName = classByName;
            this.expander = new ProjectClassExpander(code);
        }
    }

    private MethodNode findHandleMethod(ModuleNode module, Map<String, ClassNode> classByName) {
        // 用户类里的 handle（静态风格）优先
        for (ClassNode cn : module.getClasses()) {
            for (MethodNode m : cn.getMethods()) {
                if ("handle".equals(m.getName())) {
                    return m;
                }
            }
        }
        // 脚本顶层 def handle（module.getMethods()）
        for (MethodNode m : module.getMethods()) {
            if ("handle".equals(m.getName())) {
                return m;
            }
        }
        return null;
    }

    private void collectInputs(MethodNode handle, ParseContext ctx, List<ScriptParsedParam> out) {
        Parameter[] parameters = handle.getParameters();
        boolean expanded = false;
        if (parameters != null) {
            for (Parameter p : parameters) {
                String[] funcParam = funcParamMeta(p);
                String paramName = funcParam[0] != null ? funcParam[0] : p.getName();
                String paramDescription = funcParam[1];
                ClassNode type = p.getType();
                ClassNode userClass = resolveUserClass(type, ctx.classByName);
                if (userClass != null) {
                    // 层级结构：父参数为自定义类型，字段放入 fields
                    String typeText = typeNodeText(type);
                    List<ScriptParsedParam> fields = expandFields(userClass, FunctionParamCategoryEnum.INPUT,
                            "ANNOTATION", ctx, new LinkedHashSet<>(), 1);
                    out.add(ScriptParsedParam.builder()
                            .name(paramName)
                            .type(ScriptParamTypeMapper.map(typeText))
                            .rawType(typeText)
                            .category(FunctionParamCategoryEnum.INPUT)
                            .source("ANNOTATION")
                            .description(paramDescription)
                            .fields(fields)
                            .build());
                    expanded = true;
                } else if (!isObjectType(type)) {
                    String typeText = typeNodeText(type);
                    Class<?> projectClass = ctx.expander.resolve(type.getName());
                    if (projectClass != null) {
                        // 工程内类（import 进来的 VO/DTO）：rawType 用真实全限定名，字段反射展开下一级
                        out.add(ScriptParsedParam.builder()
                                .name(paramName)
                                .type(ScriptParamTypeMapper.map(typeText))
                                .rawType(projectClass.getName())
                                .category(FunctionParamCategoryEnum.INPUT)
                                .source("ANNOTATION")
                                .description(paramDescription)
                                .fields(ctx.expander.expandFields(projectClass, FunctionParamCategoryEnum.INPUT,
                                        new LinkedHashSet<>(), 1))
                                .build());
                    } else {
                        // 集合参数：元素类型决定下一级结构（List<OrbitPoint> 展开字段）与展示（List<Double> 标元素类型）
                        String elementType = extractCollectionElementType(type);
                        List<ScriptParsedParam> elementFields = elementType == null ? null
                                : expandCollectionElementFields(type, FunctionParamCategoryEnum.INPUT, ctx);
                        out.add(ScriptParsedParam.builder()
                                .name(paramName)
                                .type(ScriptParamTypeMapper.map(typeText))
                                .rawType(elementType == null ? typeText : genericTypeText(type))
                                .elementType(elementType)
                                .category(FunctionParamCategoryEnum.INPUT)
                                .source("ANNOTATION")
                                .description(paramDescription)
                                .fields(elementFields)
                                .build());
                    }
                    expanded = true;
                }
            }
        }
        if (!expanded) {
            // 启发层：无类型入参（def handle(input)）→ 扫 body 里 input.xxx 成员访问
            inferInputsFromBody(handle, out);
        }
    }

    /**
     * 读取形参上的 {@code @FuncParam} 注解，返回 {@code [name, description]}；无注解时两项均为 null。
     * <p>CONVERSION 阶段注解类型可能尚未解析成全限定名，按简单名 {@code FuncParam} 匹配。</p>
     */
    private static String[] funcParamMeta(Parameter p) {
        for (AnnotationNode annotation : p.getAnnotations()) {
            if (!"FuncParam".equals(simpleName(annotation.getClassNode().getName()))) {
                continue;
            }
            return new String[]{constantText(annotation.getMember("name")), constantText(annotation.getMember("description"))};
        }
        return new String[]{null, null};
    }

    /** 注解成员取字符串字面量值；非字面量（表达式）返回 null。 */
    private static String constantText(Expression expression) {
        if (expression instanceof ConstantExpression constant && constant.getValue() != null) {
            return String.valueOf(constant.getValue());
        }
        return null;
    }

    private void collectOutputs(MethodNode handle, ParseContext ctx, List<ScriptParsedParam> out) {
        ClassNode returnType = handle.getReturnType();
        ClassNode userClass = resolveUserClass(returnType, ctx.classByName);
        if (userClass != null) {
            // 层级结构：返回类型为自定义类时，父参数带 fields
            String typeText = typeNodeText(returnType);
            List<ScriptParsedParam> fields = expandFields(userClass, FunctionParamCategoryEnum.OUTPUT,
                    "ANNOTATION", ctx, new LinkedHashSet<>(), 1);
            out.add(ScriptParsedParam.builder()
                    .name(typeText)
                    .type(ScriptParamTypeMapper.map(typeText))
                    .rawType(typeText)
                    .category(FunctionParamCategoryEnum.OUTPUT)
                    .source("ANNOTATION")
                    .fields(fields)
                    .build());
            return;
        }
        Class<?> projectClass = ctx.expander.resolve(returnType.getName());
        if (projectClass != null) {
            // 老契约：返回工程内 VO（如 FunctionResultVO），出参统一命名 result，字段反射展开下一级
            out.add(ScriptParsedParam.builder()
                    .name("result")
                    .type(ScriptParamTypeMapper.map(typeNodeText(returnType)))
                    .rawType(projectClass.getName())
                    .category(FunctionParamCategoryEnum.OUTPUT)
                    .source("ANNOTATION")
                    .fields(ctx.expander.expandFields(projectClass, FunctionParamCategoryEnum.OUTPUT,
                            new LinkedHashSet<>(), 1, typeVarBindings(projectClass, returnType),
                            (className, category, visited, depth) -> expandScriptType(className, category, ctx, visited, depth)))
                    .build());
            return;
        }
        // 返回集合（List<OrbitPoint> / OrbitPoint[]）：外层类型名查不到脚本内类，元素类型才是业务结构
        List<ScriptParsedParam> elementFields = expandCollectionElementFields(returnType, FunctionParamCategoryEnum.OUTPUT, ctx);
        if (elementFields != null) {
            String collectionText = genericTypeText(returnType);
            out.add(ScriptParsedParam.builder()
                    .name("result")
                    .type(ScriptParamTypeMapper.map(collectionText))
                    .rawType(collectionText)
                    .elementType(extractCollectionElementType(returnType))
                    .category(FunctionParamCategoryEnum.OUTPUT)
                    .source("ANNOTATION")
                    .fields(elementFields)
                    .build());
            return;
        }
        if (!isObjectType(returnType) && !"void".equals(returnType.getName())) {
            // 返回标量：作为单个 result 输出
            String returnText = typeNodeText(returnType);
            out.add(ScriptParsedParam.builder()
                    .name("result")
                    .type(ScriptParamTypeMapper.map(returnText))
                    .rawType(returnText)
                    .category(FunctionParamCategoryEnum.OUTPUT)
                    .source("ANNOTATION")
                    .build());
            return;
        }
        // 启发层：返回 map 字面量 → 收集键
        inferOutputsFromBody(handle, out);
    }

    /**
     * 集合类型的元素字段：返回「一个元素」的结构模板。
     * 元素本身仍是集合时（{@code List<List<Point>>} 的元素是 {@code List<Point>}）保留一层 list 节点，
     * 其 fields 为内层元素模板，不再直接拍平到最内层标量字段；元素是业务类时展开其字段
     * （{@code List<Point>} → [latitude, longitude]），与单层口径一致。
     */
    private List<ScriptParsedParam> expandCollectionElementFields(ClassNode collectionType,
                                                                  FunctionParamCategoryEnum category,
                                                                  ParseContext ctx) {
        return collectionElementTemplate(collectionType, category, ctx, 1);
    }

    /**
     * 递归构造集合的元素模板：元素是集合则保留一层 list 节点并下钻，元素是业务类则展开其字段；
     * 元素不是可展开结构（{@code List<String>}、{@code List<Map<String,Object>>}）时返回 null，
     * 由调用方回落标量层，与改造前一致。
     */
    private List<ScriptParsedParam> collectionElementTemplate(ClassNode collectionType,
                                                              FunctionParamCategoryEnum category,
                                                              ParseContext ctx, int depth) {
        if (depth > ProjectClassExpander.MAX_FIELD_DEPTH) {
            return null;
        }
        ClassNode element = collectionElementNode(collectionType);
        if (element == null) {
            return null;
        }
        ClassNode innerElement = collectionElementNode(element);
        if (innerElement != null) {
            // 元素还是集合（List<List<X>>）：保留这一层 list 节点，fields 装内层元素模板
            List<ScriptParsedParam> inner = collectionElementTemplate(element, category, ctx, depth + 1);
            if (inner == null) {
                return null;
            }
            return List.of(ScriptParsedParam.builder()
                    .name("element")
                    .type(FunctionParamTypeEnum.LIST)
                    .rawType(genericTypeText(element))
                    .elementType(genericTypeText(innerElement))
                    .category(category)
                    .source("ANNOTATION")
                    .fields(inner)
                    .build());
        }
        // 元素是业务类：先按脚本内类展开（AST），认不出再试工程内类（反射）
        String elementSimple = typeNodeText(element);
        List<ScriptParsedParam> fields = expandScriptType(elementSimple, category,
                ctx, new LinkedHashSet<>(), depth);
        return fields != null ? fields
                : ctx.expander.expandFieldsByName(elementSimple, category, new LinkedHashSet<>(), depth);
    }

    /** 集合元素本身还是集合（如 {@code List<List<X>>}），需要保留中间 list 节点而非拍平。 */
    private boolean isMultiLevelCollection(ClassNode type) {
        ClassNode element = collectionElementNode(type);
        return element != null && collectionElementNode(element) != null;
    }

    private List<ScriptParsedParam> expandFields(ClassNode userClass, FunctionParamCategoryEnum category, String source,
                                                    ParseContext ctx, Set<String> visited, int depth) {
        List<ScriptParsedParam> fields = new ArrayList<>();
        if (depth > ProjectClassExpander.MAX_FIELD_DEPTH) {
            return fields;
        }
        Set<String> seen = new LinkedHashSet<>();
        userClass.getProperties().forEach(prop -> {
            String name = prop.getName();
            if (seen.add(name)) {
                String propTypeText = typeNodeText(prop.getType());
                String elementType = extractCollectionElementType(prop.getType());
                ScriptParsedParam.ScriptParsedParamBuilder fb = ScriptParsedParam.builder()
                        .name(name)
                        .type(ScriptParamTypeMapper.map(propTypeText))
                        // 入参集合字段保留泛型文本供 referenceType 补全；出参口径不变
                        .rawType(elementType != null && category == FunctionParamCategoryEnum.INPUT
                                ? genericTypeText(prop.getType()) : propTypeText)
                        .elementType(elementType)
                        .category(category)
                        .source(source);
                // 字段类型本身也是自定义类 → 递归展开
                ClassNode nestedClass = resolveUserClass(prop.getType(), ctx.classByName);
                if (nestedClass != null && visited.add(propTypeText)) {
                    fb.fields(expandFields(nestedClass, category, source, ctx, visited, depth + 1));
                } else if (isMultiLevelCollection(prop.getType())) {
                    // 多级集合（List<List<X>>）：保留中间 list 节点，不拍平到最内层
                    fb.fields(collectionElementTemplate(prop.getType(), category, ctx, depth + 1));
                } else {
                    // 集合泛型：List<Admin> → 剥到最内层元素类递归展开
                    String innermost = innermostElementType(prop.getType());
                    ClassNode elemNode = innermost == null ? null : lookupScriptClass(innermost, ctx);
                    if (elemNode != null && visited.add(innermost)) {
                        fb.fields(expandFields(elemNode, category, source, ctx, visited, depth + 1));
                    } else {
                        // 脚本内类没命中 → 试工程内类（import 进来的 VO/DTO），反射展开下一级
                        fb.fields(ctx.expander.expandFieldsByName(
                                innermost == null ? prop.getType().getName() : innermost, category, visited, depth + 1));
                    }
                }
                fields.add(fb.build());
            }
        });
        return fields;
    }

    /** 脚本内类查表：全限定名与简单名都试（{@link #typeNodeText} 已把类型还原成简单名）。 */
    private ClassNode lookupScriptClass(String typeText, ParseContext ctx) {
        ClassNode exact = ctx.classByName.get(typeText);
        return exact != null ? exact : ctx.classByName.get(simpleName(typeText));
    }

    /**
     * 泛型形参名到脚本写的泛型实参文本的绑定（如 {@code T → List<OrbitInfo>}）。
     * <p>反射只认得 {@code FunctionResultVO<T>} 里的类型变量，实参只写在脚本签名上；按声明顺序配对，
     * 没写实参、通配符或 Object 的留给下一位，展开时按未绑定处理，与改造前口径一致。</p>
     */
    private Map<String, String> typeVarBindings(Class<?> projectClass, ClassNode returnType) {
        GenericsType[] arguments = returnType == null ? null : returnType.getGenericsTypes();
        var variables = projectClass.getTypeParameters();
        if (arguments == null || arguments.length == 0 || variables.length == 0) {
            return Map.of();
        }
        Map<String, String> bindings = new LinkedHashMap<>();
        for (int i = 0; i < variables.length && i < arguments.length; i++) {
            ClassNode argument = arguments[i].getType();
            if (argument == null || isObjectType(argument)) {
                continue;
            }
            bindings.put(variables[i].getName(), genericTypeText(argument));
        }
        return bindings;
    }

    /** 带泛型实参的类型文本（{@code List<OrbitInfo>}）；{@link #typeNodeText} 会把泛型丢掉，这里要留着才能定位元素类 */
    private String genericTypeText(ClassNode type) {
        if (type == null) {
            return "";
        }
        if (type.isArray()) {
            return genericTypeText(type.getComponentType()) + "[]";
        }
        String base = simpleName(type.getName());
        GenericsType[] generics = type.getGenericsTypes();
        if (generics == null || generics.length == 0) {
            return base;
        }
        StringBuilder text = new StringBuilder(base).append('<');
        for (int i = 0; i < generics.length; i++) {
            if (i > 0) {
                text.append(',');
            }
            text.append(genericTypeText(generics[i].getType()));
        }
        return text.append('>').toString();
    }

    /**
     * 泛型实参指向脚本内类（如 {@code class OrbitInfo}）时的字段展开：这类只存在于脚本源码里、
     * 不在 classpath 上，反射拿不到，只能按 AST 展开。不是脚本内类时返回 null，由调用方回落工程内类。
     */
    private List<ScriptParsedParam> expandScriptType(String className, FunctionParamCategoryEnum category,
                                                     ParseContext ctx, Set<String> visited, int depth) {
        ClassNode node = lookupScriptClass(className, ctx);
        if (node == null || !visited.add(node.getName())) {
            return null;
        }
        return expandFields(node, category, "ANNOTATION", ctx, visited, depth);
    }

    private void inferInputsFromBody(MethodNode handle, List<ScriptParsedParam> out) {
        Parameter[] parameters = handle.getParameters();
        if (parameters == null || parameters.length == 0) {
            return;
        }
        Set<String> paramNames = new LinkedHashSet<>();
        for (Parameter p : parameters) {
            paramNames.add(p.getName());
        }
        BodyAccessCollector collector = new BodyAccessCollector(paramNames);
        handle.getCode().visit(collector);
        Set<String> seen = new LinkedHashSet<>();
        for (String field : collector.getAccessed()) {
            if (seen.add(field)) {
                out.add(ScriptParsedParam.builder()
                        .name(field)
                        .type(FunctionParamTypeEnum.OBJECT)
                        .category(FunctionParamCategoryEnum.INPUT)
                        .source("INFERRED")
                        .build());
            }
        }
    }

    private void inferOutputsFromBody(MethodNode handle, List<ScriptParsedParam> out) {
        Set<String> keys = new LinkedHashSet<>();
        // 显式 return（ClassCodeVisitorSupport 会下钻 if/try/for 等嵌套语句）
        ReturnMapKeyVisitor visitor = new ReturnMapKeyVisitor();
        handle.getCode().visit(visitor);
        keys.addAll(visitor.getKeys());
        // 隐式返回：CONVERSION 阶段不会自动补 return，方法体末表达式即返回值需单独采
        Expression implicit = implicitReturnExpression(handle.getCode());
        if (implicit != null) {
            collectMapKeys(implicit, keys);
        }
        for (String key : keys) {
            out.add(ScriptParsedParam.builder()
                    .name(key)
                    .type(FunctionParamTypeEnum.OBJECT)
                    .category(FunctionParamCategoryEnum.OUTPUT)
                    .source("INFERRED")
                    .build());
        }
    }

    /** 取方法体的“末表达式”（可能是 ReturnStatement 或 ExpressionStatement），无则 null。 */
    private Expression implicitReturnExpression(Statement code) {
        Statement last = code;
        if (code instanceof BlockStatement) {
            List<Statement> statements = ((BlockStatement) code).getStatements();
            if (statements.isEmpty()) {
                return null;
            }
            last = statements.get(statements.size() - 1);
        }
        if (last instanceof ReturnStatement) {
            return ((ReturnStatement) last).getExpression();
        }
        if (last instanceof ExpressionStatement) {
            return ((ExpressionStatement) last).getExpression();
        }
        return null;
    }

    /** 收集一个 map 字面量表达式的键。 */
    private void collectMapKeys(Expression expr, Set<String> keys) {
        if (expr instanceof MapExpression) {
            for (MapEntryExpression entry : ((MapExpression) expr).getMapEntryExpressions()) {
                String literal = entry.getKeyExpression().getText();
                if (literal != null && !literal.isBlank()) {
                    keys.add(literal.replaceAll("^['\"]|['\"]$", ""));
                }
            }
        }
    }

    /** 把 ClassNode 还原成类型文本，交给统一的 ScriptParamTypeMapper。 */
    private String typeNodeText(ClassNode type) {
        if (type == null) {
            return "";
        }
        if (type.isArray()) {
            return "array";
        }
        return simpleName(type.getName());
    }

    /** 从集合类型中提取泛型元素类型名（如 List<Admin> → "Admin"），非集合返回 null。 */
    private String extractCollectionElementType(ClassNode type) {
        ClassNode element = collectionElementNode(type);
        return element == null ? null : typeNodeText(element);
    }

    /**
     * 多层集合递归剥壳后的最内层元素类型（{@code List<List<Point>>} → "Point"）；
     * 只有落到业务类才有下一级结构，非集合返回 null。
     */
    private String innermostElementType(ClassNode type) {
        ClassNode element = collectionElementNode(type);
        if (element == null) {
            return null;
        }
        ClassNode deeper;
        while ((deeper = collectionElementNode(element)) != null) {
            element = deeper;
        }
        return typeNodeText(element);
    }

    /** 集合/数组的直接元素类型节点；非集合返回 null。 */
    private ClassNode collectionElementNode(ClassNode type) {
        if (type == null) {
            return null;
        }
        // 数组类型：元素类型就是 componentType
        if (type.isArray()) {
            return type.getComponentType();
        }
        String name = type.getName().toLowerCase();
        if (COLLECTION_LIKE.stream().noneMatch(name::endsWith)) {
            return null;
        }
        GenericsType[] generics = type.getGenericsTypes();
        return generics == null || generics.length == 0 ? null : generics[0].getType();
    }

    private boolean isObjectType(ClassNode type) {
        if (type == null) {
            return true;
        }
        String name = type.getName();
        return "java.lang.Object".equals(name) || "Object".equals(name) || "def".equals(name);
    }

    private ClassNode resolveUserClass(ClassNode type, Map<String, ClassNode> classByName) {
        if (type == null || isObjectType(type)) {
            return null;
        }
        ClassNode exact = classByName.get(type.getName());
        if (exact != null) {
            return exact;
        }
        return classByName.get(simpleName(type.getName()));
    }

    private static String simpleName(String fullName) {
        if (fullName == null) {
            return "";
        }
        int dot = fullName.lastIndexOf('.');
        String name = dot >= 0 ? fullName.substring(dot + 1) : fullName;
        // 脚本内嵌套类在 AST 里是 Outer$Inner，按 $ 再截一次才能和形参上写的 Inner 对上
        int dollar = name.lastIndexOf('$');
        return dollar >= 0 ? name.substring(dollar + 1) : name;
    }

    private static void closeQuietly(GroovyClassLoader loader) {
        if (loader == null) {
            return;
        }
        try {
            loader.clearCache();
            loader.close();
        } catch (IOException ignored) {
        }
    }

    /** 扫描函数体里对入参变量的成员访问（input.xxx）。 */
    private static final class BodyAccessCollector extends ClassCodeVisitorSupport {
        /** Groovy 内置元属性，不当作业务入参。 */
        private static final Set<String> BUILTIN_PROPS =
                Set.of("class", "metaClass", "owner", "thisObject", "beanInfo");
        private final Set<String> paramNames;
        private final Set<String> accessed = new LinkedHashSet<>();

        private BodyAccessCollector(Set<String> paramNames) {
            this.paramNames = paramNames;
        }

        @Override
        public void visitPropertyExpression(PropertyExpression expression) {
            Expression object = expression.getObjectExpression();
            if (object instanceof VariableExpression
                    && paramNames.contains(((VariableExpression) object).getName())) {
                String prop = expression.getPropertyAsString();
                if (prop != null && !prop.isBlank() && !BUILTIN_PROPS.contains(prop)) {
                    accessed.add(prop);
                }
            }
            super.visitPropertyExpression(expression);
        }

        @Override
        protected SourceUnit getSourceUnit() {
            return null;
        }

        Set<String> getAccessed() {
            return accessed;
        }
    }

    /** 扫描函数体内所有 return 语句里的 map 字面量键（含嵌套 if/try/for）。 */
    private static final class ReturnMapKeyVisitor extends ClassCodeVisitorSupport {
        private final Set<String> keys = new LinkedHashSet<>();

        @Override
        public void visitReturnStatement(ReturnStatement statement) {
            Expression expr = statement.getExpression();
            if (expr instanceof MapExpression) {
                for (MapEntryExpression entry : ((MapExpression) expr).getMapEntryExpressions()) {
                    String literal = entry.getKeyExpression().getText();
                    if (literal != null && !literal.isBlank()) {
                        keys.add(literal.replaceAll("^['\"]|['\"]$", ""));
                    }
                }
            }
            super.visitReturnStatement(statement);
        }

        @Override
        protected SourceUnit getSourceUnit() {
            return null;
        }

        Set<String> getKeys() {
            return keys;
        }
    }
}
