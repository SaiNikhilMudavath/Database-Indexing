package in.ac.iitd.db362.index.bplustree;

import in.ac.iitd.db362.index.Index;
import in.ac.iitd.db362.parser.Operator;
import in.ac.iitd.db362.parser.QueryNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Starter code for BPlusTree Implementation
 * @param <T> The type of the key.
 */
public class BPlusTreeIndex<T> implements Index<T> {

    protected static final Logger logger = LogManager.getLogger();

    private final Class<T> type;

    // Note: Do not rename this variable; the test cases will set this when testing. You can however initialize it with a
    // different value for testing your code.
    public static int ORDER = 4;

    // The attribute being indexed
    private String attribute;

    // Our Values are all integers (rowIds)
    private Node<T, Integer> root;
    private final int order; // Maximum children per node

    /** Constructor to initialize the B+ Tree with a given order */
    public BPlusTreeIndex(Class<T> type, String attribute) {
        this.type = type;
        this.attribute = attribute;
        this.order = ORDER;
        this.root = new Node<>();
        this.root.isLeaf = true;
    }

    @Override
    public List<Integer> evaluate(QueryNode node) {
        logger.info("Evaluating predicate using B+ Tree index on attribute " + attribute + " for operator " + node.operator);
        //TODO: Implement me!
        if((node.operator).equals(Operator.RANGE))
        {
            T key1; T key2;
            if(type==Integer.class) key1=type.cast(Integer.parseInt(node.value));
            else if(type==Double.class) key1=type.cast(Double.parseDouble(node.value));
            else if(type==String.class) key1=type.cast(node.value);
            else if(type==LocalDate.class) key1=type.cast(LocalDate.parse(node.value));
            else key1=null;

            if(type==Integer.class) key2=type.cast(Integer.parseInt(node.secondValue));
            else if(type==Double.class) key2=type.cast(Double.parseDouble(node.secondValue));
            else if(type==String.class) key2=type.cast(node.secondValue);
            else if(type==LocalDate.class) key2=type.cast(LocalDate.parse(node.secondValue));
            else key2=null;

            return rangeQuery(key1, false, key2, false);
        }
        else if((node.operator).equals(Operator.GT))
        {
            T key1;
            if(type==Integer.class) key1=type.cast(Integer.parseInt(node.value));
            else if(type==Double.class) key1=type.cast(Double.parseDouble(node.value));
            else if(type==String.class) key1=type.cast(node.value);
            else if(type==LocalDate.class) key1=type.cast(LocalDate.parse(node.value));
            else key1=null;

            Node<T,Integer> curr=root;
            while(!curr.isLeaf) curr=curr.children.get(curr.children.size()-1);
            T key2=curr.keys.get(curr.keys.size()-1);

            return rangeQuery(key1, false, key2, true);
        }
        else if((node.operator).equals(Operator.LT))
        {
            // return rangeQuery(, false, null, false)
            Node<T,Integer> curr=root;
            while(!curr.isLeaf) curr=curr.children.get(0);
            T key1=curr.keys.get(0);

            T key2;
            if(type==Integer.class) key2=type.cast(Integer.parseInt(node.value));
            else if(type==Double.class) key2=type.cast(Double.parseDouble(node.value));
            else if(type==String.class) key2=type.cast(node.value);
            else if(type==LocalDate.class) key2=type.cast(LocalDate.parse(node.value));
            else key2=null;

            // System.out.println("got a less than range query with key1 "+key1+" and key2 "+key2);
            return rangeQuery(key1, true, key2, false);
        }
        else if((node.operator).equals(Operator.EQUALS))
        {
            T key;
            if(type==Integer.class) key=type.cast(Integer.parseInt(node.value));
            else if(type==Double.class) key=type.cast(Double.parseDouble(node.value));
            else if(type==String.class) key=type.cast(node.value);
            else if(type==LocalDate.class) key=type.cast(LocalDate.parse(node.value));
            else key=null;

            return search(key);
        }
        return null;
    }

    private int custom_search(List<T> keys,T key)
    {
        for(int i=0;i<keys.size();i++)
        {
            int comp=compareboth(keys.get(i), key);
            //System.out.println("comparing "+keys.get(i)+" "+key+" and comp result is "+comp);
            if(comp>=0) return i;
            // else if(comp==0) return i+1;
        }
        return keys.size();
    }

    private Node<T,Integer> findleafnode(Node<T,Integer> root, T key,ArrayList<Node<T,Integer>> stack)
    {
        Node<T,Integer> current=root;
        if(current.keys==null)
        {
            current.keys=new ArrayList<>();
            current.children=new ArrayList<>();
        }
        while(!current.isLeaf)
        {
            int i=0;
            stack.add(current);
            while(i<current.keys.size() && compareboth(key,current.keys.get(i))>=0) i++;
            current=current.getChild(i);
        }
        if(current.keys==null)
        {
            current.keys=new ArrayList<>();
            current.children=new ArrayList<>();
        }
        return current;
    }

    private void insertintoparent(Node<T,Integer> node,Node<T,Integer> newnode,Node<T,Integer> parent,T key,ArrayList<Node<T,Integer>> stack)
    {
        //System.out.println("inserting into parent and parent is "+(parent!=null ? "not null":"null"));
        if(parent==null)
        {
            Node<T,Integer> newroot=new Node<>();
            newroot.isLeaf=false;newroot.keys=new ArrayList<>();newroot.values=new ArrayList<>();newroot.children=new ArrayList<>();
            newroot.keys.add(key);
            newroot.children.add(node);
            newroot.children.add(newnode);
            root=newroot;
            //System.out.println("new root is "+root.keys);
            return;
        }
        //System.out.println("parent keys is: "+parent.keys);
        int ins_idx=custom_search(parent.keys, key); //change collections

        parent.keys.add(ins_idx,key);
        parent.children.add(ins_idx+1,newnode);

        //System.out.println("parent keys is: "+parent.keys);

        if(parent.keys.size()>=order)
        {
            Node<T,Integer> nextpar;
            if(stack.size()>0) nextpar=stack.remove(stack.size()-1);
            else nextpar=null;

            splitinternalnode(nextpar,parent,stack);
        }
    }

    private void splitinternalnode(Node<T,Integer> parent,Node<T,Integer> node,ArrayList<Node<T,Integer>> stack)
    {
        //System.out.println("Splitting internal node");
        int mid=node.keys.size()/2;
        T midkey=node.keys.get(mid);
        //System.out.println("mid key is "+midkey);

        Node<T,Integer> newnode=new Node<>();
        newnode.isLeaf=false;
        newnode.keys=new ArrayList<>();
        newnode.children=new ArrayList<>();

        newnode.keys.addAll(node.keys.subList(mid+1,node.keys.size()));
        newnode.children.addAll(node.children.subList(mid+1,node.children.size()));

        node.keys.subList(mid,node.keys.size()).clear();
        node.children.subList(mid+1,node.children.size()).clear();

        //System.out.println("internal split complete and old node is "+node.keys+" new node is "+newnode.keys);

        insertintoparent(node, newnode, parent, midkey, stack);
    }

    private void splitleaf(Node<T,Integer> node,Node<T,Integer> parent,ArrayList<Node<T,Integer>> stack)
    {
        //System.out.println("splitting leaf\n");
        int mid=node.keys.size()/2;

        Node<T,Integer> newnode=new Node<>();newnode.isLeaf=true;
        newnode.keys=new ArrayList<>();
        newnode.values=new ArrayList<>();
        newnode.children=new ArrayList<>();
        
        //.sublist(indexfrom,indexto) includes indexfrom and excludes indexto
        newnode.keys.addAll(node.keys.subList(mid, node.keys.size())); 
        newnode.values.addAll(node.values.subList(mid, node.values.size()));
        newnode.children.addAll(node.children.subList(mid, node.children.size()));
        //same logic for sublist as above
        node.keys.subList(mid,node.keys.size()).clear();
        node.values.subList(mid,node.values.size()).clear();
        node.children.subList(mid, node.children.size()).clear();

        newnode.next=node.next;
        node.next=newnode;
        //System.out.println("split complete and node is "+node.keys+" new node is "+newnode.keys);
        //System.out.println("parent stack is "+stack);
        insertintoparent(node,newnode,parent,newnode.keys.get(0),stack);
    }

    @Override
    public void insert(T key, int rowId) {
        //TODO: Implement me!
        ArrayList<Node<T,Integer>> stack=new ArrayList<>();
        Node<T,Integer> node=findleafnode(root,key,stack);
        //System.out.println("node.key is "+node.keys+" node.values is "+node.values+'\n');
        if(node.values==null) node.values=new ArrayList<>();

        int ins_idx=custom_search(node.keys, key); //change
        //System.out.println("inserting "+key+" at index "+ins_idx+'\n');

        if(ins_idx<node.keys.size() && node.keys.get(ins_idx).equals(key)) //duplicate
        {
            //System.out.println("double key and inserting into overflow nodes\n");
            Node<T,Integer> overflow_node=node.children.get(ins_idx);
            overflow_node.values.add(rowId);
            return;
        }
        else
        {
            node.keys.add(ins_idx,key);
            node.values.add(ins_idx,rowId);

            Node<T,Integer> overflow_node=new Node<>();
            overflow_node.values=new ArrayList<>();
            // overflow_node.values.add(rowId);
            node.children.add(ins_idx,overflow_node);

            Node<T,Integer> parent;
            if(stack.size()>0) parent=stack.remove(stack.size()-1);
            else parent=null;

            //System.out.println("node.keys.size is "+node.keys.size()+" order is "+order);
            if(node.keys.size()>=order) splitleaf(node,parent,stack);
        }
    }

    @Override
    public boolean delete(T key) {
        //TODO: Bonus
        return false;
    }

    @Override
    public List<Integer> search(T key) {
        //TODO: Implement me!
        //Note: When searching for a key, use Node's getChild() and getNext() methods. Some test cases may fail otherwise!
        List<Integer> rowids=new ArrayList<>();
        ArrayList<Node<T,Integer>> stack=new ArrayList<>();
        Node<T,Integer> node=findleafnode(root, key, stack);
        for(int i=0;i<node.keys.size();i++)
        {
            //System.out.println("node.keys is "+node.keys);
            if(node.keys.get(i).equals(key))
            {
                //System.out.println("key at index "+i);
                rowids.add(node.values.get(i));
                rowids.addAll(node.children.get(i).values);
            }
        }
        return rowids;
    }

    private int man_compare_strings(String s1,String s2)
    {
        int l1=s1.length();int l2=s2.length();int min_len= l1<l2 ? l1:l2;
        for(int i=0;i<min_len;i++)
        {
            if(s1.charAt(i)>s2.charAt(i)) return 1;
            if(s1.charAt(i)<s2.charAt(i)) return -1;
        }
        if(l1>l2) return 1;
        else if(l1<l2) return -1;
        return 0;
    }

    private int compareboth(T k1,T k2)
    {
        if(k1 instanceof Integer && k2 instanceof Integer)
        {
            int a=(Integer) k1;int b=(Integer) k2;
            if(a>b) return 1;
            else if(a==b) return 0;
            else return -1;
        }
        else if(k1 instanceof Double && k2 instanceof Double)
        {
            double a=(Double) k1;double b=(Double) k2;
            if(a>b) return 1;
            else if(a==b) return 0;
            else return -1;
        }
        else if(k1 instanceof String && k2 instanceof String)
        {
            String a=(String) k1;String b=(String) k2;
            return man_compare_strings(a,b);
        }
        else if(k1 instanceof LocalDate && k2 instanceof LocalDate)
        {
            LocalDate a=(LocalDate) k1;LocalDate b=(LocalDate) k2;
            if(a.isAfter(b)) return 1;
            else if(a.isBefore(b)) return -1;
            else return 0;
        }
        return -5;
    }
    /**
     * Function that evaluates a range query and returns a list of rowIds.
     * e.g., 50 < x <=75, then function can be called as rangeQuery(50, false, 75, true)
     * @param startKey
     * @param startInclusive
     * @param endKey
     * @param endInclusive
     * @return all rowIds that satisfy the range predicate
     */
    List<Integer> rangeQuery(T startKey, boolean startInclusive, T endKey, boolean endInclusive) {
        //TODO: Implement me!
        //Note: When searching, use Node's getChild() and getNext() methods. Some test cases may fail otherwise!

        List<Integer> rowids=new ArrayList<>();
        ArrayList<Node<T,Integer>> stack=new ArrayList<>();
        Node<T,Integer> node=findleafnode(root,startKey,stack);

        while(node!=null)
        {
            for(int i=0;i<node.keys.size();i++)
            {
                boolean low,up;
                if(startInclusive) low=(compareboth(startKey,node.keys.get(i)) <=0);
                else low=(compareboth(startKey,node.keys.get(i)) <0);

                if(endInclusive) up=(compareboth(endKey,node.keys.get(i)) >=0);
                else up=(compareboth(endKey,node.keys.get(i)) >0);

                // System.out.println("comparing "+node.keys.get(i)+" low is "+low+" up is "+up);
                if(low&&up)
                {
                    // System.out.println("adding value "+node.values.get(i));
                    rowids.add(node.values.get(i));
                    rowids.addAll(node.children.get(i).values);
                }
                if(!up)
                {
                    // System.out.println("rowids is "+rowids);
                    return rowids;
                }
            }
            node=node.getNext();
        }
        return rowids;
    }

    /**
     * Traverse leaf nodes and collect all keys in sorted order
     * @return all Keys
     */
    public List<T> getAllKeys() {
        // TODO: Implement me!

        Node<T,Integer> curr=root;
        while (!curr.isLeaf)  curr=curr.getChild(0);
        List<T> allkeys=new ArrayList<>();
        while (curr!=null)
        {
            for(int i=0;i<curr.keys.size();i++)
            {
                allkeys.add(curr.keys.get(i));
                for(int j=0;j<curr.children.get(i).values.size();j++) allkeys.add(curr.keys.get(i));
            }
            curr=curr.next;
        }
        return allkeys;
    }

    /**
     * Compute tree height by traversing from root to leaf
     * @return Height of the b+ tree
     */
    public int getHeight() {
        // TODO: Implement me!
        
        int height=0;
        Node<T,Integer> curr=root;
        while(!curr.isLeaf)
        {
            curr=curr.getChild(0);
            height++;
        }
        return height;
    }

    /**
     * Funtion that returns the order of the BPlusTree
     * Note: Do not remove this function!
     * @return
     */
    public int getOrder() {
        return order;
    }


    public String getAttribute() {
        return attribute;
    }

    public Node<T, Integer> getRoot() {
        return root;
    }


    @Override
    public String prettyName() {
        return "B+Tree Index";
    }

    public void printTree() {
        printTree(root, 0);
    }

    private void printTree(Node<T, Integer> node, int level) {
        if (node == null) {
            return;
        }
        System.out.print("Level " + level + ": ");
        if (node.isLeaf) {
            for (int i = 0; i < node.keys.size(); i++) {
                System.out.print(node.keys.get(i) + " ");
            }
            System.out.println();
        } else {
            for (int i = 0; i < node.keys.size(); i++) {
                System.out.print(node.keys.get(i) + " ");
            }
            System.out.println();
            for (int i = 0; i < node.children.size(); i++) {
                printTree(node.children.get(i), level + 1);
            }
        }
    }

    public static void main(String[] args) {
        System.out.println("Testing B+ Tree Index");
        BPlusTreeIndex<Integer> bPlusTreeIndex = new BPlusTreeIndex<>(Integer.class, "age");
        System.out.println("Inserting 2");
        bPlusTreeIndex.insert(2, 20);
        System.out.println("Inserting 3");
        bPlusTreeIndex.insert(3, 30);
        System.out.println("Inserting duplicate 3");
        bPlusTreeIndex.insert(3, 31);
        System.out.println("Inserting 4");
        bPlusTreeIndex.insert(4, 40);
        System.out.println("Inserting 5");
        bPlusTreeIndex.insert(5, 50);
        System.out.println("Inserting 6");
        bPlusTreeIndex.insert(6, 60);
        System.out.println("Inserting duplicate 6");
        bPlusTreeIndex.insert(6, 61);
        System.out.println("Inserting duplicate 6");
        bPlusTreeIndex.insert(6, 63);
        System.out.println("Inserting 1");
        bPlusTreeIndex.insert(1, 10);
        System.out.println("Inserting 7");
        bPlusTreeIndex.insert(7, 70);
        System.out.println("Inserting 8");
        bPlusTreeIndex.insert(8, 80);
        System.out.println("Inserting 9");
        bPlusTreeIndex.insert(9, 90);
        System.out.println("Inserting 10");
        bPlusTreeIndex.insert(10, 100);
        System.out.println("Inserting 11");
        bPlusTreeIndex.insert(11, 110);
        bPlusTreeIndex.printTree();
        System.out.println("Inserting 12");
        bPlusTreeIndex.insert(12, 120);
        System.out.println("Inserting 13");
        bPlusTreeIndex.insert(13, 130);
        System.out.println("Inserting 14");
        bPlusTreeIndex.insert(14, 140);
        System.out.println("Inserting 15");
        bPlusTreeIndex.insert(15, 150);
        System.out.println("Inserting 16");
        bPlusTreeIndex.insert(16, 160);
        System.out.println("Inserting 17");
        bPlusTreeIndex.insert(17, 170);
        bPlusTreeIndex.printTree();
        List<Integer> result = bPlusTreeIndex.search(3);
        System.out.println("Search result: " + result);
    }
}
