package com.lg.algorithmconcept.graphstructure;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**有向图实现
 * @PackageName: com.lg.algorithmconcept.graphstructure
 * @ClassName: Digraph
 * @Description: 基于邻接表（Adjacency List）实现的有向图。
 *               顶点使用 0 ~ V-1 的整数编号，每个顶点维护一条链表，
 *               保存由该顶点直接指向的所有邻接顶点，适合存储稀疏图。
 * @author: lg
 * @data: 2026/10/12 11:02
 */
public class Digraph {
    private final int V;//顶点总数，创建后不可变
    private int E;//有向边总数
    private final List<List<Integer>> adj;//邻接表，adj.get(v) 存放所有由 v 指向的顶点

    /**构造一个包含指定顶点数、不含任何边的空有向图
     * @param V 顶点数量，必须为非负整数
     */
    public Digraph(int V) {
        if (V < 0) {
            throw new IllegalArgumentException("顶点数不能为负: " + V);
        }
        this.V = V;
        this.E = 0;
        //初始化邻接表，为每个顶点创建一条空链表
        this.adj = new ArrayList<>(V);
        for (int v = 0; v < V; v++) {
            adj.add(new ArrayList<>());
        }
    }

    /**添加一条从顶点 v 指向顶点 w 的有向边
     * 有向图只维护单向关系，因此仅在 v 的邻接表中追加 w
     * @param v 起点
     * @param w 终点
     */
    public void addEdge(int v, int w) {
        validateVertex(v);
        validateVertex(w);
        adj.get(v).add(w);
        E++;
    }

    /**获取顶点 v 的所有直接后继（即由 v 指向的顶点）
     * 返回副本以避免外部修改内部邻接表结构
     * @param v 目标顶点
     * @return v 的邻接顶点列表
     */
    public List<Integer> adj(int v) {
        validateVertex(v);
        return new ArrayList<>(adj.get(v));
    }

    /**获取顶点 v 的出度（由 v 指出的边数量）
     * 出度即 v 邻接表中元素的个数，时间复杂度 O(1)
     * @param v 目标顶点
     * @return v 的出度
     */
    public int outdegree(int v) {
        validateVertex(v);
        return adj.get(v).size();
    }

    /**获取顶点 v 的入度（指向 v 的边数量）
     * 需遍历所有顶点的邻接表进行统计，时间复杂度 O(V + E)
     * @param v 目标顶点
     * @return v 的入度
     */
    public int indegree(int v) {
        validateVertex(v);
        int degree = 0;
        for (int i = 0; i < V; i++) {
            for (int w : adj.get(i)) {
                if (w == v) {
                    degree++;
                }
            }
        }
        return degree;
    }

    /**生成并返回当前有向图的反转图
     * 反转图将所有边的方向颠倒：原图 v -> w 变为反转图 w -> v
     * @return 反转后的新有向图
     */
    public Digraph reverse() {
        Digraph reversed = new Digraph(V);
        for (int v = 0; v < V; v++) {
            for (int w : adj.get(v)) {
                //原边 v -> w，在反转图中添加 w -> v
                reversed.addEdge(w, v);
            }
        }
        return reversed;
    }

    /**深度优先遍历，返回从起点 start 可达的所有顶点
     * 使用显式栈模拟递归过程，避免深层递归导致的栈溢出
     * @param start 遍历起点
     * @return 可达顶点列表（含起点，按访问顺序排列）
     */
    public List<Integer> dfs(int start) {
        validateVertex(start);
        boolean[] visited = new boolean[V];//标记顶点是否已被访问
        List<Integer> order = new ArrayList<>();//记录访问顺序
        java.util.Deque<Integer> stack = new java.util.ArrayDeque<>();
        stack.push(start);
        while (!stack.isEmpty()) {
            int v = stack.pop();
            if (visited[v]) {
                continue;
            }
            visited[v] = true;
            order.add(v);
            //将未访问的邻接顶点压栈，逆序压入以尽量贴近递归 DFS 的访问次序
            List<Integer> neighbors = adj.get(v);
            for (int i = neighbors.size() - 1; i >= 0; i--) {
                int w = neighbors.get(i);
                if (!visited[w]) {
                    stack.push(w);
                }
            }
        }
        return order;
    }

    /**广度优先遍历，返回从起点 start 可达的所有顶点
     * 使用队列逐层扩展，可得到从起点出发的最短（最少边数）访问层次
     * @param start 遍历起点
     * @return 可达顶点列表（含起点，按层次顺序排列）
     */
    public List<Integer> bfs(int start) {
        validateVertex(start);
        boolean[] visited = new boolean[V];
        List<Integer> order = new ArrayList<>();
        Queue<Integer> queue = new LinkedList<>();
        visited[start] = true;
        queue.offer(start);
        while (!queue.isEmpty()) {
            int v = queue.poll();
            order.add(v);
            for (int w : adj.get(v)) {
                if (!visited[w]) {
                    visited[w] = true;
                    queue.offer(w);
                }
            }
        }
        return order;
    }

    /**获取顶点总数
     * @return 顶点数 V
     */
    public int V() {
        return V;
    }

    /**获取有向边总数
     * @return 边数 E
     */
    public int E() {
        return E;
    }

    /**校验顶点编号是否在合法区间 [0, V) 内
     * @param v 待校验的顶点
     */
    private void validateVertex(int v) {
        if (v < 0 || v >= V) {
            throw new IllegalArgumentException("顶点编号非法: " + v + "，合法区间为 [0, " + V + ")");
        }
    }

    /**以邻接表形式输出有向图，每行格式为 "v: w1 w2 ..."
     * @return 图的可读字符串表示
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("V = ").append(V).append(", E = ").append(E).append(System.lineSeparator());
        for (int v = 0; v < V; v++) {
            sb.append(v).append(":");
            for (int w : adj.get(v)) {
                sb.append(' ').append(w);
            }
            sb.append(System.lineSeparator());
        }
        return sb.toString();
    }

    public static void main(String[] args) {
        Digraph digraph = new Digraph(5);
        digraph.addEdge(0, 1);
        digraph.addEdge(0, 2);
        digraph.addEdge(1, 3);
        digraph.addEdge(2, 3);
        digraph.addEdge(3, 4);

        System.out.println("顶点数: " + digraph.V() + ", 边数: " + digraph.E());
        System.out.println("顶点 3 的出度: " + digraph.outdegree(3) + ", 入度: " + digraph.indegree(3));
        System.out.println("从 0 开始 DFS: " + digraph.dfs(0));
        System.out.println("从 0 开始 BFS: " + digraph.bfs(0));
        System.out.println("原图:");
        System.out.print(digraph);
        System.out.println("反转图:");
        System.out.print(digraph.reverse());
    }

}
