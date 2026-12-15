package com.aircas.ptr.foundry.ontology.utils;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrimaryKeyDdlTest {

    @Test
    void keepsIdentifierWithinPostgresqlByteLimitAndStable() {
        var original = "pg_parameter_limit_reproducer_20261215_stress_detail"
                + "_pg_parameter_limit_reproducer_20261215_id_idx";

        var shortened = PrimaryKeyDdl.shortenIdentifier(original);

        assertTrue(shortened.getBytes(StandardCharsets.UTF_8).length <= 63);
        assertEquals(shortened, PrimaryKeyDdl.shortenIdentifier(original));
    }

    @Test
    void differentLongIdentifiersKeepDifferentHashSuffixes() {
        var commonPrefix = "这是一个很长的中文子表名称用于验证UTF8字节边界和防止截断重名_";

        var first = PrimaryKeyDdl.shortenIdentifier(commonPrefix + "first");
        var second = PrimaryKeyDdl.shortenIdentifier(commonPrefix + "second");

        assertTrue(first.getBytes(StandardCharsets.UTF_8).length <= 63);
        assertTrue(second.getBytes(StandardCharsets.UTF_8).length <= 63);
        assertNotEquals(first, second);
    }

    @Test
    void leavesShortIdentifierUnchanged() {
        assertEquals("object_detail", PrimaryKeyDdl.shortenIdentifier("object_detail"));
    }
}
