package com.dev.quikkkk.migrations;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import static org.assertj.core.api.Assertions.assertThat;
class AiActionIntegrityMigrationTest {
 @Test void v113ContainsExecutionStateAndIntegrityGuards() throws Exception {
  String sql=Files.readString(Paths.get("src/main/resources/db/migration/V113__harden_ai_action_integrity.sql"));
  assertThat(sql).contains("EXECUTING","ck_ai_action_registry_status","ck_ai_action_registry_type","ux_ai_action_active_preview");
 }

 @Test void v114AddsFailureRecoveryAndExecutionTimestamps() throws Exception {
  String sql=Files.readString(Paths.get("src/main/resources/db/migration/V114__harden_ai_action_observability.sql"));
  assertThat(sql).contains("executing_date","failed_date","FAILED","idx_ai_action_registry_stale_execution");
 }
}
