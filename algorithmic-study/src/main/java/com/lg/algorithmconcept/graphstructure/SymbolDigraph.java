package com.lg.algorithmconcept.graphstructure;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**符号有向图（支持字符串等有业务含义的顶点名）
 * @PackageName: com.lg.algorithmconcept.graphstructure
 * @ClassName: SymbolDigraph
 * @Description: 在整数下标版 {@link Digraph} 之上封装一层「顶点名 ↔ 整数下标」的双向映射，
 *               对外使用顶点名（如城市名、课程名）操作，内部仍复用高效的 0~V-1 下标存储。
 *               顶点在第一次出现时自动分配下标，无需预先知道顶点总数。
 * @author: lg
 * @data: 2026/10/12 11:02
 */
public class SymbolDigraph {
    private final Map<String, Integer> nameToId;//顶点名 -> 整数下标，用于 O(1) 定位
    private final List<String> idToName;//整数下标 -> 顶点名，下标即列表位置，用于反向还原
    private final List<List<Integer>> adj;//邻接表，adj.get(v) 存放由下标 v 指向的所有下标
    private int E;//有向边总数

    /**构造一个空的符号有向图，顶点在 addEdge 时按需动态加入
     */
    public SymbolDigraph() {
        this.nameToId = new HashMap<>();
        this.idToName = new ArrayList<>();
        this.adj = new ArrayList<>();
        this.E = 0;
    }

    /**获取顶点名对应的整数下标，若该顶点第一次出现则分配一个新下标
     * 分配新下标时会同步扩容 idToName 与 adj，保证三者下标一致
     * @param name 顶点名
     * @return 顶点对应的整数下标
     */
    private int idOf(String name) {
        Integer id = nameToId.get(name);
        if (id != null) {
            return id;
        }
        //新顶点：分配当前规模作为下标，并同步扩容映射表与邻接表
        int newId = idToName.size();
        nameToId.put(name, newId);
        idToName.add(name);
        adj.add(new ArrayList<>());
        return newId;
    }

    /**添加一条从顶点 from 指向顶点 to 的有向边，顶点不存在时自动创建
     * @param from 起点顶点名
     * @param to   终点顶点名
     */
    public void addEdge(String from, String to) {
        int v = idOf(from);
        int w = idOf(to);
        adj.get(v).add(w);
        E++;
    }

    /**判断图中是否包含指定顶点名
     * @param name 顶点名
     * @return 存在返回 true，否则返回 false
     */
    public boolean contains(String name) {
        return nameToId.containsKey(name);
    }

    /**获取顶点 name 的所有直接后继顶点名
     * @param name 起点顶点名
     * @return 由 name 直接指向的顶点名列表
     */
    public List<String> adj(String name) {
        int v = requireId(name);
        List<String> result = new ArrayList<>();
        for (int w : adj.get(v)) {
            result.add(idToName.get(w));
        }
        return result;
    }

    /**深度优先遍历，返回从起点 start 可达的所有顶点名
     * 委托给整数下标版 {@link Digraph#dfs(int)} 完成实际遍历，再把下标翻译回顶点名
     * @param start 遍历起点顶点名
     * @return 可达顶点名列表（按访问顺序排列）
     */
    public List<String> dfs(String start) {
        List<String> result = new ArrayList<>();
        for (int v : toDigraph().dfs(requireId(start))) {
            result.add(idToName.get(v));
        }
        return result;
    }

    /**广度优先遍历，返回从起点 start 可达的所有顶点名
     * 委托给整数下标版 {@link Digraph#bfs(int)} 完成实际遍历，再把下标翻译回顶点名
     * @param start 遍历起点顶点名
     * @return 可达顶点名列表（按层次顺序排列）
     */
    public List<String> bfs(String start) {
        List<String> result = new ArrayList<>();
        for (int v : toDigraph().bfs(requireId(start))) {
            result.add(idToName.get(v));
        }
        return result;
    }

    /**获取顶点总数
     * @return 顶点数 V
     */
    public int V() {
        return idToName.size();
    }

    /**获取有向边总数
     * @return 边数 E
     */
    public int E() {
        return E;
    }

    /**将当前符号图转换为等价的整数下标版 {@link Digraph}
     * 下标沿用内部映射，便于直接复用 Digraph 上的其他算法（如 reverse、拓扑排序等）
     * @return 转换后的整数下标有向图
     */
    public Digraph toDigraph() {
        Digraph digraph = new Digraph(V());
        for (int v = 0; v < adj.size(); v++) {
            for (int w : adj.get(v)) {
                digraph.addEdge(v, w);
            }
        }
        return digraph;
    }

    /**根据顶点名获取其整数下标，不存在时抛出异常
     * @param name 顶点名
     * @return 对应的整数下标
     */
    private int requireId(String name) {
        Integer id = nameToId.get(name);
        if (id == null) {
            throw new IllegalArgumentException("顶点不存在: " + name);
        }
        return id;
    }

    /**以邻接表形式输出符号有向图，每行格式为 "顶点名: 后继1 后继2 ..."
     * @return 图的可读字符串表示
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("V = ").append(V()).append(", E = ").append(E).append(System.lineSeparator());
        for (int v = 0; v < adj.size(); v++) {
            sb.append(idToName.get(v)).append(":");
            for (int w : adj.get(v)) {
                sb.append(' ').append(idToName.get(w));
            }
            sb.append(System.lineSeparator());
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        SymbolDigraph graph = new SymbolDigraph();
        graph.addEdge("北京", "上海");
        graph.addEdge("北京", "广州");
        graph.addEdge("上海", "深圳");
        graph.addEdge("广州", "深圳");
        graph.addEdge("深圳", "香港");

        System.out.println("顶点数: " + graph.V() + ", 边数: " + graph.E());
        System.out.println("北京 的后继: " + graph.adj("北京"));
        System.out.println("从 北京 开始 DFS: " + graph.dfs("北京"));
        System.out.println("从 北京 开始 BFS: " + graph.bfs("北京"));
        System.out.println("完整图:");
        System.out.print(graph);
    }

}
