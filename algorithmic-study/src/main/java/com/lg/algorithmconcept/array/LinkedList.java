package com.lg.algorithmconcept.array;

/**链表实现
 * @PackageName: com.lg.algorithmconcept.array
 * @ClassName: LinkedList
 * @Description: 单链表的简单实现，支持尾部追加、按值删除、获取长度及打印操作
 * @author: lg
 * @data: 2026/10/9 17:21
 */
public class LinkedList {
    private Node head;//头节点，指向链表第一个元素，为空表示空链表
    private Node tail;//尾节点，指向链表最后一个元素，用于 O(1) 尾部追加
    private int size;//链表当前节点数量


    /**链表节点
     * 单链表节点，包含数据域 data 和指向下一个节点的指针 next
     */
    private static class Node {
        private int data;//数据域
        private Node next;//指针域，指向下一个节点

        public Node(int data) {
            this.data = data;
        }
    }


    /**尾部追加节点
     * 借助 tail 引用直接挂接到尾部，时间复杂度 O(1)
     * @param data 待添加的数据
     */
    public void add(int data) {
        Node newNode = new Node(data);
        if (head == null) {
            //空链表，新节点既是头节点也是尾节点
            head = newNode;
            tail = newNode;
        } else {
            //挂接到当前尾节点之后，并更新 tail
            tail.next = newNode;
            tail = newNode;
        }
        size++;
    }

    /**删除第一个值等于 data 的节点
     * @param data 待删除的数据
     */
    public void delete(int data){
        if (head == null) return;//空链表，无需删除
        if (head.data == data) {
            //待删除的是头节点，直接让 head 指向下一个节点
            head = head.next;
            //若删除后链表为空，tail 也需同步置空
            if (head == null) {
                tail = null;
            }
            size--;
            return;
        }
        Node current = head;
        //遍历查找待删除节点的前驱节点（current.next 即为待删除节点）
        while (current.next != null && current.next.data != data) {
            current = current.next;
        }
        if (current.next != null) {
            //跳过待删除节点，完成删除
            current.next = current.next.next;
            //若删除的是尾节点，前驱节点 current 成为新的尾节点
            if (current.next == null) {
                tail = current;
            }
            size--;
        }
    }

    /**获取链表节点数量
     * @return 当前节点个数
     */
    public int size() {
        return size;
    }

    /**打印链表所有元素（以空格分隔）
     */
    public void printList() {
        Node current = head;
        while (current != null) {
            System.out.print(current.data + " ");
            current = current.next;
        }
        System.out.println();
    }

    /**判断链表中是否存在值等于 data 的节点
     * 从头节点开始遍历，命中即返回，时间复杂度 O(n)
     * @param data 待查找的数据
     * @return 存在返回 true，否则返回 false
     */
    public boolean contain(int data) {
        //遍历链表，将命中判断合并进循环条件，命中或到达链表尾部时退出
        for (Node current = head; current != null; current = current.next) {
            if (current.data == data) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) {
        LinkedList linkedList = new LinkedList();
        linkedList.add(1);
        linkedList.add(2);
        linkedList.add(3);
        linkedList.printList();
        System.out.println("Size: " + linkedList.size());
    }

}
