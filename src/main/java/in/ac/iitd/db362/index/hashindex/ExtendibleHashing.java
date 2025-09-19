package in.ac.iitd.db362.index.hashindex;

import in.ac.iitd.db362.index.Index;
import in.ac.iitd.db362.parser.QueryNode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;


/**
 * Starter code for Extendible Hashing
 * @param <T> The type of the key.
 */
public class ExtendibleHashing<T> implements Index<T> {

    protected static final Logger logger = LogManager.getLogger();

    private final Class<T> type;

    private String attribute; // attribute that we are indexing

   // Note: Do not rename the variable! You can initialize it to a different value for testing your code.
    public static int INITIAL_GLOBAL_DEPTH = 10;


    // Note: Do not rename the variable! You can initialize it to a different value for testing your code.
    public static int BUCKET_SIZE = 4;

    private int globalDepth;

    // directory is the bucket address table backed by an array of bucket pointers
    // the array offset (can be computed using the provided hashing scheme) allows accessing the bucket
    private Bucket<T>[] directory;


    /** Constructor */
    @SuppressWarnings("unchecked")
    public ExtendibleHashing(Class<T> type, String attribute) {
        this.type = type;
        this.globalDepth = INITIAL_GLOBAL_DEPTH;
        int directorySize = 1 << globalDepth;
        this.directory = new Bucket[directorySize];
        for (int i = 0; i < directorySize; i++) {
            directory[i] = new Bucket<>(globalDepth);
        }
        this.attribute = attribute;
    }


    @Override
    public List<Integer> evaluate(QueryNode node) {
        logger.info("Evaluating predicate using Hash index on attribute " + attribute + " for operator " + node.operator);
        // TODO: Implement me!

        T key;
        if(type==Integer.class) key=type.cast(Integer.parseInt(node.value));
        else if(type==Double.class) key=type.cast(Double.parseDouble(node.value));
        else if(type==String.class) key=type.cast(node.value);
        else if(type==LocalDate.class) key=type.cast(LocalDate.parse(node.value));
        else key=null;

        return search(key);

    }

    private int getbucindex(T key,int depth)
    {
        // System.out.println("in get buc index");
        // System.out.println(key.getClass().getName());
        if(key instanceof Integer)
        {
            // System.out.println("integer class");
        }
        if (key instanceof Integer) return HashingScheme.getDirectoryIndex((Integer) key,depth);
        else if (key instanceof Double) return HashingScheme.getDirectoryIndex((Double) key,depth);
        else if (key instanceof String) return HashingScheme.getDirectoryIndex((String) key,depth);
        else if (key instanceof LocalDate) return HashingScheme.getDirectoryIndex((LocalDate) key,depth);
        else return -1;
    }

    @Override
    public void insert(T key, int rowId) {
        // TODO: Implement insertion logic with bucket splitting and/or doubling the address table

        int buc_index=getbucindex(key,globalDepth);
        Bucket<T> this_bucket=this.directory[buc_index];
        // System.out.println("inserting "+key+" at index "+buc_index+" rowid is "+rowId);
        if(this_bucket.size==BUCKET_SIZE) 
        {
            // System.out.println("this_bucket is "+Arrays.toString(this_bucket.keys));
            boolean same_keys=true;
            for(int i=0;i<this_bucket.size;i++)
            {
                if(!this_bucket.keys[i].equals(key))
                {
                    // System.out.println("different keys are "+this_bucket.keys[i]+" "+key);
                    same_keys=false;break;
                }
            }
            if(same_keys)
            {
                // System.out.println("in same keys\n");
                int ld=this_bucket.localDepth;
                Bucket<T> prevBucket=null;
                while(this_bucket!=null && this_bucket.size==BUCKET_SIZE)
                {
                    prevBucket=this_bucket;
                    this_bucket=this_bucket.next;
                }
                if(this_bucket==null)
                {
                    this_bucket=new Bucket<>(ld);
                    prevBucket.next=this_bucket;
                }
                Bucket<T> curr_buck=this_bucket;
                curr_buck.keys[curr_buck.size]=key;
                curr_buck.values[curr_buck.size]=rowId;
                curr_buck.size++;
                // printTable();
                return;
            }
            else //different keys
            {
                // System.out.println("in different keys\n");
                if(this_bucket.localDepth<globalDepth)  //create a bucket and assign the directory pointer to the bucket
                {
                    int ld=this_bucket.localDepth;
                    Bucket<T> up=new Bucket<>(ld+1);
                    Bucket<T> down=new Bucket<>(ld+1);
                    Bucket<T> up_itr=up;
                    Bucket<T> down_itr=down;
                    Bucket<T> curr=this_bucket;
                    while(curr!=null)
                    {
                        for(int i=0;i<curr.size;i++)
                        {
                            int newbuc_idx=getbucindex(curr.keys[i],ld+1);
                            if ((newbuc_idx & (1 << ld)) == 0) 
                            {
                                if(up_itr.size==BUCKET_SIZE)
                                {
                                    up_itr.next=new Bucket<>(ld+1);
                                    up_itr=up_itr.next;
                                }
                                up_itr.keys[up_itr.size]=curr.keys[i];
                                up_itr.values[up_itr.size]=curr.values[i];
                                up_itr.size++;
                            }
                            else
                            {
                                if(down_itr.size==BUCKET_SIZE)
                                {
                                    down_itr.next=new Bucket<>(ld+1);
                                    down_itr=down_itr.next;
                                }
                                down_itr.keys[down_itr.size]=curr.keys[i];
                                down_itr.values[down_itr.size]=curr.values[i];
                                down_itr.size++;
                            }
                        }
                        curr=curr.next;
                    }
                    for(int i=0;i<directory.length;i++)
                    {
                        if(directory[i]==this_bucket)
                        {
                            int up_or_down=(i & (1 << ld));
                            if(up_or_down==0) directory[i]=up; //or down how to diff ?
                            else directory[i]=down;
                        }
                    }
                    insert(key, rowId);
                    return;
                }
                else if(this_bucket.localDepth==globalDepth)
                {
                    //double the directory and then create a new bucket and assignt the directory pointer
                    // System.out.println("local depth == global depth");
                    globalDepth++;
                    int newdir_size=1<<globalDepth;
                    int ld=this_bucket.localDepth;
                    
                    @SuppressWarnings("unchecked")
                    Bucket<T>[] new_directory=new Bucket[newdir_size];

                    for(int i=0;i<directory.length;i++)
                    {
                        new_directory[i]=directory[i];
                        new_directory[i+(newdir_size/2)]=directory[i];
                    }
                    directory=new_directory;
                    
                    Bucket<T> up=new Bucket<>(ld+1);
                    Bucket<T> down=new Bucket<>(ld+1);
                    Bucket<T> up_itr=up;
                    Bucket<T> down_itr=down;
                    Bucket<T> curr=this_bucket;
                    while(curr!=null)
                    {
                        for(int i=0;i<curr.size;i++)
                        {
                            int newbuc_idx=getbucindex(curr.keys[i],ld+1);
                            // System.out.println("new buk index is "+newbuc_idx);
                            if ((newbuc_idx&(1<<ld))==0)
                            {
                                if(up_itr.size==BUCKET_SIZE)
                                {
                                    up_itr.next=new Bucket<>(ld+1);
                                    up_itr=up_itr.next;
                                }
                                up_itr.keys[up_itr.size]=curr.keys[i];
                                up_itr.values[up_itr.size]=curr.values[i];
                                up_itr.size++;
                            }
                            else
                            {
                                if(down_itr.size==BUCKET_SIZE)
                                {
                                    down_itr.next=new Bucket<>(ld+1);
                                    down_itr=down_itr.next;
                                }
                                down_itr.keys[down_itr.size]=curr.keys[i];
                                down_itr.values[down_itr.size]=curr.values[i];
                                down_itr.size++;
                            }
                        }
                        curr=curr.next;
                    }
                    for(int i=0;i<directory.length;i++)
                    {
                        if(directory[i]==this_bucket)
                        {
                            int up_or_down=(i & (1 << ld));
                            if(up_or_down==0) directory[i]=up; //or down how to diff ?
                            else directory[i]=down;
                        }
                    }
                    // System.out.println("new directory respective pointers iniitialized\n");
                    // printTable();
                    //as of now two buckets are created and respective pointers are assigned in the directory

                    insert(key, rowId);
                    return;
                }
            }
        }
        else //case when bucket has empty slots
        {
            // System.out.print("bucket is not full\n");
            this_bucket.keys[this_bucket.size]=key;
            this_bucket.values[this_bucket.size]=rowId;
            this_bucket.size++;
            // printTable();
            // System.out.print("this bucket has: "+this_bucket.size+" "+this_bucket.keys[0]+'\n');
        }
    }


    @Override
    public boolean delete(T key) {
        // TODO: (Bonus) Implement deletion logic with bucket merging and/or shrinking the address table
        return false;
    }


    @Override
    public List<Integer> search(T key) {
        // TODO: Implement search logic
        // printTable();
        List<Integer> rowids = new ArrayList<>();
        if(key==null) return rowids;
        int buc_index=getbucindex(key,globalDepth);

        Bucket<T> this_bucket=this.directory[buc_index];
        while(this_bucket!=null)
        {
            for(int i=0;i<this_bucket.size;i++)
            {
                if(this_bucket.keys[i].equals(key)) rowids.add(this_bucket.values[i]);
            }
            this_bucket=this_bucket.next;
        }
        // System.out.println("in hash returning rowids "+rowids);
        return rowids;
    }

    /**
     * Note: Do not remove this function!
     * @return
     */
    public int getGlobalDepth() {
        return globalDepth;
    }

    /**
     * Note: Do not remove this function!
     * @param bucketId
     * @return
     */
    public int getLocalDepth(int bucketId) {
        return directory[bucketId].localDepth;
    }

    /**
     * Note: Do not remove this function!
     * @return
     */
    public int getBucketCount() {
        return directory.length;
    }


    /**
     * Note: Do not remove this function!
     * @return
     */
    public Bucket<T>[] getBuckets() {
        return directory;
    }

    public void printTable() {
        // TODO: You don't have to, but its good to print for small scale debugging
        for(int i=0;i<directory.length;i++)
        {
            Bucket<T> temp=directory[i];
            // System.out.println("bucket:"+i+" local depth: "+temp.localDepth);
            for(int j=0;j<temp.size;j++)
            {
                // System.out.println("key: "+temp.keys[j]+" value: "+temp.values[j]);
            }   
            if(temp.next!=null)
            {
                // System.out.println("    next bucket keys and values");
                temp=temp.next;
                while(temp!=null)
                {
                    for(int j=0;j<temp.size;j++)
                    {
                        // System.out.println("    key: "+temp.keys[j]+" value: "+temp.values[j]);
                    } 
                    temp=temp.next;
                }
            }
        }
    }

    @Override
    public String prettyName() {
        return "Hash Index";
    }
}