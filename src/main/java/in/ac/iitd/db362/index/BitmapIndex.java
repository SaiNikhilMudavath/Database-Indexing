package in.ac.iitd.db362.index;

import in.ac.iitd.db362.parser.Operator;
import in.ac.iitd.db362.parser.QueryNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Starter code for a BitMap Index
 * Bitmap indexes are typically used for equality queries and rely on a BitSet.
 *
 * @param <T> The type of the key.
 */
public class BitmapIndex<T> implements Index<T> {

    protected static final Logger logger = LogManager.getLogger();

    private final Class<T> type;

    private String attribute;
    private int maxRowId;

    private Map<T, int[]> bitmaps;

    /**
     * Constructor
     *
     * @param type
     * @param attribute
     * @param maxRowId
     */
    public BitmapIndex(Class<T> type, String attribute, int maxRowId) {
        this.type = type;
        this.attribute = attribute;
        this.maxRowId = maxRowId;
        bitmaps = new HashMap<>();
    }

    /**
     * Create a empty bitmap for a given key
     * @param key
     */
    private void createBitmapForKey(T key) {
        int arraySize = (maxRowId + 31) / 32;
        bitmaps.putIfAbsent(key, new int[arraySize]);
    }


    /**
     * This has been done for you.
     * @param key The attribute value.
     * @param rowId The row ID associated with the key.
     */
    public void insert(T key, int rowId) {
        createBitmapForKey(key);
        int index = rowId / 32;
        int bitPosition = rowId % 32;
        bitmaps.get(key)[index] |= (1 << bitPosition);
    }


    @Override
    /**
     * This is only for completeness. Although one can delete a key, it will mess up rowIds
     * If a record is deleted, then an unset bit may lead to ambiguity (is false vs not exists)
     */
    public boolean delete(T key) {
        return false;
    }


    @Override
    public List<Integer> evaluate(QueryNode node) {
        logger.info("Evaluating predicate using Bitmap index on attribute " + attribute + " for operator " + node.operator);
        // TODO: implement me

        if((node.operator).equals(Operator.EQUALS))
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

    @Override
    public List<Integer> search(T key) {
    //TODO: Implement me!

        List<Integer> rowids = new ArrayList<>();
        // System.out.println("bitmaps size is "+bitmaps.size());
        if(bitmaps.containsKey(key))
        {
            // int arraySize = (maxRowId + 31) / 32;
            int arr[]=bitmaps.get(key);
            // System.out.println("arr length is "+arr.length+" arr is "+arr[0]);
            for(int i=0;i<arr.length;i++)
            {
                int entry=arr[i];
                for(int bitpos=0;bitpos<32;bitpos++)
                {
                    if((entry&(1<<bitpos))!=0) rowids.add((i*32)+bitpos);
                }
            }
        }
        return rowids;
    }

    @Override
    public String prettyName() {
        return "BitMap Index";
    }
}