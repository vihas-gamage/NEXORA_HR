import org.w3c.dom.*;
import javax.xml.parsers.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Offline Maven-cache launcher for NEXORA HR when spring-boot-maven-plugin
 * cannot download buildpack/loader-tools from Maven Central.
 */
public class RunLocal {
    private static final Path M2 = Path.of(System.getProperty("user.home"), ".m2", "repository");
    private static final Map<String, String> MANAGED_VERSIONS = new HashMap<>();
    private static final Map<String, String> PROPS = new HashMap<>();
    private static final Set<String> VISITED = new HashSet<>();
    private static final Set<Path> VISITED_BOMS = new HashSet<>();
    private static final List<String> CP = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        Path backendDir = Path.of("backend").toAbsolutePath();
        if (!Files.exists(backendDir.resolve("pom.xml"))) {
            backendDir = Path.of(".").toAbsolutePath();
        }

        // Compile offline if classes are missing
        if (!Files.exists(backendDir.resolve("target/classes/com/nexora/NexoraHrApplication.class"))) {
            Process compile = new ProcessBuilder(
                    isWindows() ? "cmd.exe" : "sh",
                    isWindows() ? "/c" : "-c",
                    "mvn -o -q -f \"" + backendDir.resolve("pom.xml") + "\" compile"
            ).inheritIO().start();
            if (compile.waitFor() != 0) {
                System.err.println("Offline compilation failed.");
                System.exit(1);
            }
        }

        // Load Spring Boot BOM + project POM
        System.out.println("Resolving offline classpath from " + M2);
        Path sbDeps = M2.resolve("org/springframework/boot/spring-boot-dependencies/3.4.3/spring-boot-dependencies-3.4.3.pom");
        loadBom(sbDeps);
        System.out.println("Loaded BOM entries: " + MANAGED_VERSIONS.size());
        Path projectPom = backendDir.resolve("pom.xml");
        Document doc = parseXml(projectPom);
        loadProperties(doc, PROPS);

        CP.add(backendDir.resolve("target/classes").toString());

        NodeList deps = directDependencies(doc.getDocumentElement());
        for (int i = 0; i < deps.getLength(); i++) {
            Element d = (Element) deps.item(i);
            String g = resolveProp(text(d, "groupId"), PROPS);
            String a = resolveProp(text(d, "artifactId"), PROPS);
            String v = resolveProp(text(d, "version"), PROPS);
            String scope = text(d, "scope");
            if ("test".equals(scope) || "provided".equals(scope)) continue;
            if (v == null || v.isBlank()) v = MANAGED_VERSIONS.get(g + ":" + a);
            resolveArtifact(g, a, v, Set.of());
        }

        // Ensure H2 is included (runtime dependency in pom.xml)
        String classPath = String.join(File.pathSeparator, CP);
        System.out.println("Starting NEXORA HR Backend (offline classpath: " + CP.size() + " entries, profile=local)...");
        if (Arrays.asList(args).contains("--print-cp")) {
            return;
        }

        Process app = new ProcessBuilder(
                "java",
                "-cp", classPath,
                "com.nexora.NexoraHrApplication",
                "--spring.profiles.active=local"
        ).inheritIO().start();
        System.exit(app.waitFor());
    }

    private static void loadBom(Path pomPath) throws Exception {
        if (!Files.exists(pomPath) || !VISITED_BOMS.add(pomPath.normalize())) return;
        Document doc = parseXml(pomPath);
        Element root = doc.getDocumentElement();
        Element parent = child(root, "parent");
        if (parent != null) {
            loadBom(pomFile(text(parent, "groupId"), text(parent, "artifactId"), text(parent, "version")));
        }
        loadProperties(doc, PROPS);
        Element dm = child(root, "dependencyManagement");
        if (dm != null) {
            Element depsEl = child(dm, "dependencies");
            if (depsEl != null) {
                NodeList list = depsEl.getElementsByTagName("dependency");
                for (int i = 0; i < list.getLength(); i++) {
                    Element d = (Element) list.item(i);
                    String g = resolveProp(text(d, "groupId"), PROPS);
                    String a = resolveProp(text(d, "artifactId"), PROPS);
                    String v = resolveProp(text(d, "version"), PROPS);
                    String type = text(d, "type");
                    String scope = text(d, "scope");
                    if ("import".equals(scope) && "pom".equals(type) && v != null) {
                        loadBom(pomFile(g, a, v));
                    } else if (g != null && a != null && v != null) {
                        MANAGED_VERSIONS.putIfAbsent(g + ":" + a, v);
                    }
                }
            }
        }
    }

    private static void resolveArtifact(String g, String a, String v, Set<String> exclusions) throws Exception {
        if (g == null || a == null || v == null || exclusions.contains(g + ":" + a)) return;
        String key = g + ":" + a;
        if (!VISITED.add(key)) return;

        Path jar = M2.resolve(g.replace('.', '/')).resolve(a).resolve(v).resolve(a + "-" + v + ".jar");
        if (Files.exists(jar)) {
            CP.add(jar.toString());
        }

        Path pom = pomFile(g, a, v);
        if (!Files.exists(pom)) return;
        Document doc = parseXml(pom);
        Map<String, String> localProps = new HashMap<>(PROPS);
        localProps.put("project.groupId", g);
        localProps.put("project.artifactId", a);
        localProps.put("project.version", v);
        Element parent = child(doc.getDocumentElement(), "parent");
        if (parent != null) {
            String pg = text(parent, "groupId");
            String pa = text(parent, "artifactId");
            String pv = text(parent, "version");
            localProps.put("project.parent.version", pv);
            loadParentProps(pomFile(pg, pa, pv), localProps);
        }
        loadProperties(doc, localProps);

        NodeList deps = directDependencies(doc.getDocumentElement());
        for (int i = 0; i < deps.getLength(); i++) {
            Element d = (Element) deps.item(i);
            String dg = resolveProp(text(d, "groupId"), localProps);
            String da = resolveProp(text(d, "artifactId"), localProps);
            String dv = resolveProp(text(d, "version"), localProps);
            String scope = text(d, "scope");
            String optional = text(d, "optional");
            if ("true".equalsIgnoreCase(optional)) continue;
            if ("test".equals(scope) || "provided".equals(scope) || "system".equals(scope)) continue;
            if (dv == null || dv.isBlank() || dv.startsWith("${")) {
                dv = MANAGED_VERSIONS.get(dg + ":" + da);
            }
            Set<String> childExcl = new HashSet<>(exclusions);
            Element exEl = child(d, "exclusions");
            if (exEl != null) {
                NodeList exList = exEl.getElementsByTagName("exclusion");
                for (int j = 0; j < exList.getLength(); j++) {
                    Element ex = (Element) exList.item(j);
                    childExcl.add(text(ex, "groupId") + ":" + text(ex, "artifactId"));
                }
            }
            if (dv != null && !dv.startsWith("${")) {
                resolveArtifact(dg, da, dv, childExcl);
            }
        }
    }

    private static void loadParentProps(Path pom, Map<String, String> target) throws Exception {
        if (!Files.exists(pom)) return;
        Document doc = parseXml(pom);
        Element parent = child(doc.getDocumentElement(), "parent");
        if (parent != null) {
            loadParentProps(pomFile(text(parent, "groupId"), text(parent, "artifactId"), text(parent, "version")), target);
        }
        loadProperties(doc, target);
    }

    private static Path pomFile(String g, String a, String v) {
        return M2.resolve(g.replace('.', '/')).resolve(a).resolve(v).resolve(a + "-" + v + ".pom");
    }

    private static Document parseXml(Path path) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return f.newDocumentBuilder().parse(path.toFile());
    }

    private static void loadProperties(Document doc, Map<String, String> target) {
        Element propsEl = child(doc.getDocumentElement(), "properties");
        if (propsEl == null) return;
        NodeList children = propsEl.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (n instanceof Element e) {
                target.put(e.getTagName(), e.getTextContent().trim());
            }
        }
    }

    private static NodeList directDependencies(Element root) {
        Element deps = child(root, "dependencies");
        if (deps == null) return new NodeList() {
            public Node item(int index) { return null; }
            public int getLength() { return 0; }
        };
        return deps.getElementsByTagName("dependency");
    }

    private static Element child(Element parent, String name) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node n = children.item(i);
            if (n instanceof Element e && name.equals(e.getTagName())) return e;
        }
        return null;
    }

    private static String text(Element parent, String tag) {
        Element e = child(parent, tag);
        return e != null ? e.getTextContent().trim() : null;
    }

    private static String resolveProp(String val, Map<String, String> props) {
        if (val == null) return null;
        for (int pass = 0; pass < 3 && val.contains("${"); pass++) {
            int s = val.indexOf("${");
            int e = val.indexOf("}", s);
            if (e < 0) break;
            String key = val.substring(s + 2, e);
            String rep = props.get(key);
            if (rep == null) break;
            val = val.substring(0, s) + rep + val.substring(e + 1);
        }
        return val;
    }

    private static boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("win");
    }
}
