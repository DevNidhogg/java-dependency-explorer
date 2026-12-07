# Source Atlas

A Java source inspection tool for finding local class references and cyclic dependency candidates before restructuring a codebase. It uses the Java compiler's syntax-tree API rather than matching imports with a regular expression.

![Source Atlas exploring the example package](docs/media/screenshot.png)

## The engineering problem

Classes that reference one another in cycles can make it harder to isolate modules, define ownership and understand the consequences of a change. Source Atlas builds a directed graph from source-level references, presents the incoming and outgoing neighbors of a selected type, and groups mutually reachable types using strongly connected components.

The graph is an architectural investigation aid, not a definitive build dependency model. References are candidates derived from syntax, and a human must review them before refactoring.

## Running an inspection

Use a full JDK 17 or later. Run `run.bat` or `sh run.sh`. Select the root of a Java source tree. The list can be filtered by qualified class name. Select a type to examine its neighborhood and cyclic groups, or export candidate edges as CSV. The sample project is available from the toolbar. Recompile using `build.bat` or `sh build.sh`.

## Source ingestion

`Engine.scan` walks the selected directory without following symbolic directory links. It accepts up to 1,500 Java files, each no larger than 4 MB. The JDK compiler parses the files with annotation processing disabled. It does not compile or execute the inspected project.

Each top-level type contributes a qualified name, package, source path, import declarations and identifiers/member selections extracted by a `TreeScanner`. A sorted type index enables matching explicit imports, fully qualified names and same-package references. Wildcard imports also contribute candidates. Self-references are removed.

```java
JavacTask task = (JavacTask) compiler.getTask(
    null, fm, d, List.of("-proc:none"), null,
    fm.getJavaFileObjectsFromPaths(files));
for (CompilationUnitTree cu : task.parse()) {
    // Inspect declarations and collect source identifiers.
}
```

## Graph and cycle analysis

The graph is stored as a sorted map from each qualified type to a sorted set of outgoing neighbors. Tarjan's algorithm tracks discovery indices, low-link values and an active stack. When a node's low-link equals its discovery index, the active stack is popped to form a strongly connected component. Components containing more than one type are displayed as cyclic groups.

For V types and E candidate edges, the strongly connected component traversal is O(V + E), ignoring map access and final sorting. The source scan itself also depends on total syntax size and matching costs. Memory is proportional to the parsed source, collected identifiers and graph size. The visualization displays at most 24 direct neighbors; the detail view and CSV include all candidate edges.

## Example

The included `shop` package has five classes. `OrderService` references `Repository`, `Invoice` and `StockService`; `StockService` references `Repository`; `Repository` references `OrderService`. `Invoice` references `Customer`. The tool finds six candidate edges and the cyclic group `OrderService`, `Repository`, `StockService`. These are real references in the supplied Java source files.

## Boundaries

The parser does not resolve the complete classpath, overloads, reflection, generated code, dependency injection, nested type identity or runtime invocation. Identifier matches can yield false positives, unused imports can create edges, and references not represented by the supported syntax may be missed. Parser diagnostics are reported, not treated as proof that the project builds. This is not a Maven/Gradle dependency resolver or static security scanner.

## Code organization

`Engine.java` contains ingestion, candidate matching and strongly connected component analysis. `Main.java` contains the desktop interface, filtered type list, graph rendering and CSV export. `examples/shop` contains the reproducible reference cycle. `dist/app.jar` is the executable.

## Verification

The included source tree was parsed with a real JDK and produced five types, six edges and one three-type cyclic component. The graphical interface was executed under Linux. Windows execution has not been verified.
