import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.*;
import java.util.stream.Collectors;

public class KruskalsEdgeReplacement {

    public static class GraphData {
        public String graphName;
        public List<Edge> edges;
        public GraphData() {}
    }

    public static class Edge {
        public String source, destination;
        public int weight;
        public Edge() {}
        public Edge(String s, String d, int w) { source = s; destination = d; weight = w; }
        public String toString() { return source + " --(" + weight + ")--> " + destination; }

        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Edge e = (Edge) o;
            return weight == e.weight &&
                    ((source.equals(e.source) && destination.equals(e.destination)) ||
                            (source.equals(e.destination) && destination.equals(e.source)));
        }

        public int hashCode() {
            return Objects.hash(weight,
                    Math.min(source.hashCode(), destination.hashCode()),
                    Math.max(source.hashCode(), destination.hashCode()));
        }
    }

    private static class DSU {
        private final Map<String, String> p = new HashMap<>();
        public void make(Set<String> v) { v.forEach(x -> p.put(x, x)); }
        public String find(String x) { return p.get(x).equals(x) ? x : p.put(x, find(p.get(x))); }
        public boolean union(String a, String b) {
            String r1 = find(a), r2 = find(b);
            if (!r1.equals(r2)) { p.put(r1, r2); return true; }
            return false;
        }
    }

    // (1) Find MST using Kruskal
    public static List<Edge> findMST(List<Edge> all, Set<String> v) {
        List<Edge> edges = new ArrayList<>(all);
        edges.sort(Comparator.comparingInt(e -> e.weight));
        DSU dsu = new DSU(); dsu.make(v);
        List<Edge> mst = new ArrayList<>();
        for (Edge e : edges)
            if (dsu.union(e.source, e.destination)) mst.add(e);
        return mst;
    }

    // (2) Find cheapest edge reconnecting components
    public static Edge findReplacement(List<Edge> mst, List<Edge> others, Set<String> v) {
        DSU dsu = new DSU(); dsu.make(v);
        mst.forEach(e -> dsu.union(e.source, e.destination));
        others.sort(Comparator.comparingInt(e -> e.weight));
        for (Edge e : others)
            if (!dsu.find(e.source).equals(dsu.find(e.destination))) return e;
        return null;
    }

    public static void main(String[] args) {
        GraphData g;
        String file = "graph.json";


        //  Load JSON data
        try (InputStream is = KruskalsEdgeReplacement.class.getClassLoader().getResourceAsStream(file)) {
            if (is == null) { System.out.println("File not found: " + file); return; }
            g = new ObjectMapper().readValue(is, GraphData.class);
        } catch (Exception e) {
            System.out.println("JSON Error: " + e.getMessage());
            return;
        }

        List<Edge> all = g.edges;
        Set<String> V = all.stream().flatMap(e -> java.util.stream.Stream.of(e.source, e.destination))
                .collect(Collectors.toSet());

        System.out.println("\nMST EDGE REPLACEMENT ");
        System.out.println("Graph: " + g.graphName);
        System.out.println("Vertices: " + V.size() + "  Edges: " + all.size());
        System.out.println("---------");

        //  Build MST
        List<Edge> mst = findMST(all, V);
        int w1 = mst.stream().mapToInt(e -> e.weight).sum();
        System.out.println("MST found (weight " + w1 + "):");
        mst.forEach(e -> System.out.println("  * " + e));

        //  Remove one and find replacement
        Edge rem = mst.stream().max(Comparator.comparingInt(e -> e.weight)).orElse(null);
        List<Edge> mst2 = mst.stream().filter(e -> !e.equals(rem)).collect(Collectors.toList());
        System.out.println("\nRemoved heaviest: " + rem);

        List<Edge> others = new ArrayList<>(all);
        others.removeAll(mst);
        others.add(rem);

        Edge rep = findReplacement(mst2, others, V);
        if (rep != null) {
            mst2.add(rep);
            int w2 = mst2.stream().mapToInt(e -> e.weight).sum();
            System.out.println("Replacement edge: " + rep);
            System.out.println("----");
            System.out.println("New MST (weight " + w2 + "):");
            mst2.forEach(e -> System.out.println("  * " + e));
            System.out.println("ΔWeight = +" + (w2 - w1));
        } else {
            System.out.println("No replacement edge found (graph disconnected).");
        }
    }
}
