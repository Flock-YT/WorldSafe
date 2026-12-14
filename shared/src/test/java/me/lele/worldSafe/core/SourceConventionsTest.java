package me.lele.worldSafe.core;

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreeScanner;
import org.junit.jupiter.api.Test;

import javax.lang.model.element.Modifier;
import javax.tools.ToolProvider;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SourceConventionsTest {
    @Test
    void checkDeclarationsWithoutLoadingPlatformClasses() throws IOException {
        List<Path> sources = new ArrayList<>();
        for (String module : List.of("shared", "bukkit", "fabric/bootstrap", "fabric/runtime/common",
                "fabric/driver/common")) {
            try (var files = Files.walk(Path.of("..", module, "src"))) {
                files.filter(path -> path.toString().endsWith(".java")).forEach(sources::add);
            }
        }
        var compiler = ToolProvider.getSystemJavaCompiler();
        try (var manager = compiler.getStandardFileManager(null, null, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(null, manager, null, null, null,
                    manager.getJavaFileObjectsFromPaths(sources));
            for (var unit : task.parse()) {
                Path file = Path.of(unit.getSourceFile().toUri());
                int number = 0;
                for (String line : Files.readAllLines(file)) {
                    number++;
                    String content = line.stripLeading();
                    if (!content.isEmpty() && !content.startsWith("*")) {
                        String indent = line.substring(0, line.length() - content.length());
                        assertTrue(indent.matches("(    )*"), file + " line " + number);
                    }
                }
                String pkg = unit.getPackageName().toString();
                assertTrue(pkg.equals("me.lele.worldSafe") || pkg.startsWith("me.lele.worldSafe."), file::toString);
                Path relative = Path.of(pkg.replace('.', '/'));
                assertTrue(file.getParent().endsWith(Path.of("src/main/java").resolve(relative))
                        || file.getParent().endsWith(Path.of("src/test/java").resolve(relative)), file::toString);
                new Declarations().scan(unit, file);
            }
        }
    }

    private static class Declarations extends TreeScanner<Void, Path> {
        private void check(Path file, String name, String pattern) {
            assertTrue(name.matches(pattern), () -> file + " invalid name " + name);
        }

        @Override
        public Void visitClass(ClassTree type, Path file) {
            String name = type.getSimpleName().toString();
            if (!name.isEmpty()) {
                check(file, name, "[A-Z][a-zA-Z0-9]*");
            }
            for (Tree member : type.getMembers()) {
                if (member instanceof VariableTree field) {
                    var flags = field.getModifiers().getFlags();
                    boolean constant = flags.contains(Modifier.STATIC) && flags.contains(Modifier.FINAL);
                    check(file, field.getName().toString(), constant ? "[A-Z][A-Z0-9_]*" : "[a-z][a-zA-Z0-9]*");
                }
            }
            return super.visitClass(type, file);
        }

        @Override
        public Void visitMethod(MethodTree method, Path file) {
            if (method.getReturnType() != null) {
                check(file, method.getName().toString(), "[a-z][a-zA-Z0-9$]*");
            }
            for (var annotation : method.getModifiers().getAnnotations()) {
                String type = annotation.getAnnotationType().toString();
                if (type.matches("(.*\\.)?(Test|ParameterizedTest|RepeatedTest|TestFactory|TestTemplate)")) {
                    assertTrue(file.toString().endsWith("Test.java"), file::toString);
                    assertTrue(file.toString().contains(Path.of("src", "test", "java").toString()), file::toString);
                }
            }
            return super.visitMethod(method, file);
        }
    }
}
