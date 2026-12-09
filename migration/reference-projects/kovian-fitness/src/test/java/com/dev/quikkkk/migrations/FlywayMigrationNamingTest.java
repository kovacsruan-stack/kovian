package com.dev.quikkkk.migrations;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import static org.assertj.core.api.Assertions.assertThat;
class FlywayMigrationNamingTest {
 private static final Pattern VERSION=Pattern.compile("^V([^_]+)__.+\\.sql$");
 @Test
 void migrationVersionsAreUnique() throws IOException {
  Path root=Paths.get("src/main/resources/db/migration");
  Map<String,List<String>> versions=new HashMap<>();
  try(var stream=Files.list(root)){
   stream.filter(p->p.getFileName().toString().endsWith(".sql")).forEach(p->{
    Matcher m=VERSION.matcher(p.getFileName().toString());
    if(m.matches()) versions.computeIfAbsent(m.group(1),k->new ArrayList<>()).add(p.getFileName().toString());
   });
  }
  var duplicates=versions.entrySet().stream().filter(e->e.getValue().size()>1).toList();
  assertThat(duplicates).as("Flyway migration versions must be unique").isEmpty();
 }
}