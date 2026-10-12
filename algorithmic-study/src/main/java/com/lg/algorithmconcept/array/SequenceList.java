package com.lg.algorithmconcept.array;

/** 顺序表 实现
 * @PackageName: com.lg.algorithmconcept.array
 * @ClassName: SequenceList
 * @Description:
 * @author: lg
 * @data: 2026/10/9 16:49
 */
public class SequenceList {
    private int[] data;

    private int length;

    private static final int DEFAULT_SIZE = 10;//初始大小

    public SequenceList() {
        this.data = new int[DEFAULT_SIZE];
        this.length = 0;
    }

    //中间插入
    public void insert(int index, int value) {
        if (index < 0 || index > length) {
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + length);
        }
        //容量不足时扩容，扩容为原来的1.5倍
        if (length == data.length) {
            int[] newData = new int[Math.max(data.length * 3 / 2, data.length + 1)];
            //将原数组中的元素复制到新数组中
            copy(newData);
        }
        for (int i = length; i > index; i--) {
            this.data[i] = this.data[i - 1];
        }
        this.data[index] = value;
        length++;
    }

    public void copy(int [] newData) {
        for (int i = 0; i < length; i++){
            newData[i] = data[i];
        }
        this.data = newData;
    }

    //末尾插入
    public void insert(int value){
        //容量不足时扩容，扩容为原来的1.5倍
        if(length == data.length){
            int[] newData = new int[Math.max(data.length * 3 / 2, data.length + 1)];
            copy(newData);
        }
        this.data[length++] = value;
    }

    //删除
    public void delete(int index){
        if(index<0|| index>=length){
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + length);
        }
        for (int i = index; i < length - 1; i++) {
            this.data[i] = this.data[i + 1];
        }
        length--;
    }

    public int get(int index){
        if(index<0|| index>=length){
            throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + length);
        }
        return this.data[index];
    }

    public String toString(){
        return "SequenceList{" +
                "data=" + java.util.Arrays.toString(this.data) +
                ", length=" + length +
                '}';
    }

    public static void main(String[] args) {
        SequenceList sequenceList = new SequenceList();
        sequenceList.insert(0, 1);
        sequenceList.insert(1, 2);
        sequenceList.insert(2, 3);
        sequenceList.insert(3, 4);
        sequenceList.insert(4, 5);
        sequenceList.insert(5, 6);
        sequenceList.insert(6, 7);
        sequenceList.insert(7, 8);
        sequenceList.insert(8, 9);
        sequenceList.insert(9, 10);
        sequenceList.insert(10, 11);
        sequenceList.insert(11, 12);
        sequenceList.insert(12, 13);
        sequenceList.insert(13, 14);
        System.out.println(sequenceList);
        System.out.println(sequenceList.get(10));
    }
}
