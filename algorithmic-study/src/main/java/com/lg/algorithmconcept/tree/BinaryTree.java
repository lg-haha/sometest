package com.lg.algorithmconcept.tree;

import java.util.ArrayList;
import java.util.List;

/**
 * 二叉搜索树实现
 *
 * @PackageName: com.lg.algorithmconcept.tree
 * @ClassName: BinaryTree
 * @Description:
 * @author: lg
 * @data: 2026/10/10 10:01
 */
public class BinaryTree {
    private TreeNode root;

    public TreeNode getRoot() {
        return root;
    }

    public static class TreeNode {
        int val;
        TreeNode left;
        TreeNode right;

        TreeNode(int x) {
            val = x;
        }
    }

    private TreeNode addRecursive(TreeNode current, int value) {
        if (current == null) {
            return new TreeNode(value);
        }
        if (value < current.val) {
            current.left = addRecursive(current.left, value);
        } else if (value > current.val) {
            current.right = addRecursive(current.right, value);
        }
        return current;
    }

    public void add(int value) {
        root = addRecursive(root, value);
    }

    /**搜索二叉搜索树中是否存在指定值
     * 利用 BST 性质逐层比较：相等命中，小则进左子树，大则进右子树，平均 O(log n)
     * @param value 待查找的值
     * @return 存在返回 true，否则返回 false
     */
    public boolean contains(int value) {
        TreeNode current = root;
        while (current != null) {
            if (value == current.val) {
                return true;//命中
            } else if (value < current.val) {
                current = current.left;//比当前小，只可能在左子树
            } else {
                current = current.right;//比当前大，只可能在右子树
            }
        }
        return false;//走到空节点仍未命中
    }

    /**删除值为 value 的节点
     * @param value 待删除的值
     */
    public void delete(int value) {
        root = deleteRecursive(root, value);
    }

    //删除双子节点时的策略开关：true 用中序后继，false 用中序前驱，交替使用以缓解单向退化
    private boolean useSuccessor = true;

    /**递归删除以 current 为根的子树中值为 value 的节点，返回删除后的新子树根
     * 分三种情况：叶子直接删；单子用孩子顶替；双子交替用「右子树最小值(后继)」或「左子树最大值(前驱)」替换后递归删除该节点
     * @param current 当前子树根节点
     * @param value   待删除的值
     * @return 删除后的子树根节点
     */
    private TreeNode deleteRecursive(TreeNode current, int value) {
        if (current == null) {
            return null;//未找到，返回空
        }
        if (value < current.val) {
            current.left = deleteRecursive(current.left, value);//目标在左子树
        } else if (value > current.val) {
            current.right = deleteRecursive(current.right, value);//目标在右子树
        } else {
            //命中待删除节点
            if (current.left == null) {
                return current.right;//无左孩子：用右孩子（可能为 null）顶替
            }
            if (current.right == null) {
                return current.left;//无右孩子：用左孩子顶替
            }
            //左右孩子都在：交替选择中序后继或中序前驱顶替，避免长期偏向一侧导致树退化
            if (useSuccessor) {
                int successor = findMin(current.right);//右子树最小值（中序后继）
                current.val = successor;
                current.right = deleteRecursive(current.right, successor);
            } else {
                int predecessor = findMax(current.left);//左子树最大值（中序前驱）
                current.val = predecessor;
                current.left = deleteRecursive(current.left, predecessor);
            }
            useSuccessor = !useSuccessor;//翻转策略，供下一次删除使用
        }
        return current;
    }

    /**查找以 node 为根的子树中的最小值（一路向左）
     * @param node 子树根节点（非空）
     * @return 最小节点值
     */
    private int findMin(TreeNode node) {
        while (node.left != null) {
            node = node.left;
        }
        return node.val;
    }

    /**查找以 node 为根的子树中的最大值（一路向右）
     * @param node 子树根节点（非空）
     * @return 最大节点值
     */
    private int findMax(TreeNode node) {
        while (node.right != null) {
            node = node.right;
        }
        return node.val;
    }

    /**中序遍历（左 -> 根 -> 右）
     * 对 BST 而言中序遍历得到的是升序序列，可用于验证或打印有序结果
     */
    public void inOrderTraversal() {
        inOrderRecursive(root);
        System.out.println();
    }

    /**递归执行中序遍历并按序输出节点值
     * @param current 当前子树根节点
     */
    private void inOrderRecursive(TreeNode current) {
        if (current == null) {
            return;
        }
        inOrderRecursive(current.left);//先遍历左子树
        System.out.print(current.val + " ");//再访问根
        inOrderRecursive(current.right);//最后遍历右子树
    }

    public void printTree() {
        printTreeRecursive(root);
    }
    /**打印二叉树结构
     * 以根节点为起点，自上而下渲染为真实树形图：根在顶部，用横梁连接左右子树
     * @param current 当前子树的根节点
     */
    private void printTreeRecursive(TreeNode current) {
        //画出树结构：空树直接返回
        if (current == null) {
            return;
        }
        //递归渲染成字符块后逐行输出
        Render render = render(current);
        for (String row : render.rows) {
            System.out.println(row);
        }
    }

    /**子树渲染结果：若干行文本 + 根节点值在块内的列锚点
     */
    private static final class Render {
        private final List<String> rows;//渲染后的多行文本
        private final int rootCol;//根节点值锚点（中间字符）所在的列下标

        private Render(List<String> rows, int rootCol) {
            this.rows = rows;
            this.rootCol = rootCol;
        }

        private int width() {
            int w = 0;
            for (String r : rows) {
                w = Math.max(w, r.length());
            }
            return w;
        }
    }

    /**递归将以 node 为根的子树渲染成字符块
     * 叶子节点直接返回单行；非叶子节点先渲染左右子块，再用横梁把它们拼接到根下方
     * @param node 当前子树根节点（非空）
     * @return 渲染块
     */
    private static Render render(TreeNode node) {
        String s = Integer.toString(node.val);
        int a = s.length() / 2;//节点值字符串的锚点（中间字符下标）
        boolean hasLeft = node.left != null;
        boolean hasRight = node.right != null;

        //叶子节点：单行即为其值，锚点取中间字符
        if (!hasLeft && !hasRight) {
            List<String> rows = new ArrayList<>();
            rows.add(s);
            return new Render(rows, a);
        }

        List<String> rows = new ArrayList<>();
        if (hasLeft && hasRight) {
            //左右子树都存在：根居中，横梁 ┌──┴──┐ 同时连接两侧
            Render left = render(node.left);
            Render right = render(node.right);
            int gap = 1;//左右块之间的额外间隔列数
            int pad = a + 1;//左侧留白，保证根值不会顶到负列
            int leftOffset = pad;
            int rightOffset = pad + left.width() + gap;
            int leftCol = leftOffset + left.rootCol;//左孩子锚点的绝对列
            int rightCol = rightOffset + right.rootCol;//右孩子锚点的绝对列
            int rootCol = (leftCol + rightCol) / 2;//根取左右孩子中点

            StringBuilder nodeRow = new StringBuilder();
            put(nodeRow, rootCol - a, s);
            rows.add(nodeRow.toString());

            StringBuilder bar = new StringBuilder();
            for (int c = leftCol; c <= rightCol; c++) {
                char ch = '─';
                if (c == leftCol) {
                    ch = '┌';
                } else if (c == rightCol) {
                    ch = '┐';
                }
                if (c == rootCol) {
                    ch = '┴';//根节点正下方的连接点
                }
                put(bar, c, ch);
            }
            rows.add(bar.toString());
            appendChildren(rows, left, leftOffset, right, rightOffset);
            return new Render(rows, rootCol);
        } else if (hasLeft) {
            //仅有左孩子：横梁 ┌─┘ 从孩子向右上方连到根
            Render left = render(node.left);
            int leftOffset = a + 1;
            int leftCol = leftOffset + left.rootCol;
            int rootCol = leftCol + 2;

            StringBuilder nodeRow = new StringBuilder();
            put(nodeRow, rootCol - a, s);
            rows.add(nodeRow.toString());

            StringBuilder bar = new StringBuilder();
            put(bar, leftCol, '┌');
            put(bar, leftCol + 1, '─');
            put(bar, leftCol + 2, '┘');
            rows.add(bar.toString());
            appendChildren(rows, left, leftOffset, null, 0);
            return new Render(rows, rootCol);
        } else {
            //仅有右孩子：横梁 └─┐ 从根向右下方连到孩子
            Render right = render(node.right);
            int rightOffset = a + 2;
            int rightCol = rightOffset + right.rootCol;
            int rootCol = rightCol - 2;

            StringBuilder nodeRow = new StringBuilder();
            put(nodeRow, rootCol - a, s);
            rows.add(nodeRow.toString());

            StringBuilder bar = new StringBuilder();
            put(bar, rootCol, '└');
            put(bar, rootCol + 1, '─');
            put(bar, rightCol, '┐');
            rows.add(bar.toString());
            appendChildren(rows, null, 0, right, rightOffset);
            return new Render(rows, rootCol);
        }
    }

    /**把左右子块按各自列偏移逐行拼接到 rows 末尾（缺失或较矮的一侧补空行）
     */
    private static void appendChildren(List<String> rows, Render left, int leftOffset,
                                       Render right, int rightOffset) {
        int lh = left != null ? left.rows.size() : 0;
        int rh = right != null ? right.rows.size() : 0;
        int h = Math.max(lh, rh);
        for (int r = 0; r < h; r++) {
            StringBuilder sb = new StringBuilder();
            if (left != null && r < lh) {
                put(sb, leftOffset, left.rows.get(r));
            }
            if (right != null && r < rh) {
                put(sb, rightOffset, right.rows.get(r));
            }
            rows.add(sb.toString());
        }
    }

    /**在指定列写入单个字符，左侧不足时用空格补齐
     */
    private static void put(StringBuilder sb, int col, char c) {
        while (sb.length() < col) {
            sb.append(' ');
        }
        if (sb.length() == col) {
            sb.append(c);
        } else {
            sb.setCharAt(col, c);
        }
    }

    /**在指定列写入字符串，左侧不足时用空格补齐
     */
    private static void put(StringBuilder sb, int col, String str) {
        while (sb.length() < col) {
            sb.append(' ');
        }
        for (int i = 0; i < str.length(); i++) {
            int p = col + i;
            if (p < sb.length()) {
                sb.setCharAt(p, str.charAt(i));
            } else {
                sb.append(str.charAt(i));
            }
        }
    }

    public static void main(String[] args) {
        BinaryTree binaryTree = new BinaryTree();
        binaryTree.add(14);
        binaryTree.add(1);
        binaryTree.add(4);
        binaryTree.add(3);
        binaryTree.add(5);
        binaryTree.add(-1);
        binaryTree.add(10);
        binaryTree.add(9);
        binaryTree.add(11);
        binaryTree.add(8);
        binaryTree.add(13);
        binaryTree.add(20);
        binaryTree.add(12);
        binaryTree.add(28);
        binaryTree.printTree();

        System.out.println("中序遍历(升序): ");
//        binaryTree.inOrderTraversal();

        System.out.println("contains(3) = " + binaryTree.contains(3));
        System.out.println("contains(9) = " + binaryTree.contains(9));

        //删除双子节点 4（中序后继为 5），删除后仍满足 BST 性质
        binaryTree.delete(4);
        System.out.println("删除 4 后:");
        binaryTree.printTree();
        binaryTree.inOrderTraversal();
    }
}
