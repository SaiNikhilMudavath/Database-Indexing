package in.ac.iitd.db362.processor;

import in.ac.iitd.db362.catalog.Catalog;
import in.ac.iitd.db362.index.Index;
import in.ac.iitd.db362.parser.Operator;
import in.ac.iitd.db362.parser.QueryNode;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

/**
 * Starter code for Query Evaluator
 */
public class QueryEvaluator {

    protected static final Logger logger = LogManager.getLogger();

    /**
     * Note: do not change or remove this function! This method **must** be called from the evaluateQuery() method
     * when processing a leaf (predicate) node.
     * @param node
     * @return row IDs for which the predicate holds.
     */
    private static List<Integer> evaluatePredicate(QueryNode node) {
        logger.info("Evaluating predicate: " + node.attribute + " " + node.operator + " " + node.value
                + (node.operator == Operator.RANGE ? " and " + node.secondValue : ""));

        //Let's get an index to work with
        Catalog catalog = Catalog.getInstance();
        Index index = catalog.getIndex(node.attribute, node.operator);

        logger.info("Using " + index.prettyName());

        return index.evaluate(node);
    }

    /**
     * Evaluate the query represented by the parse tree.
     * For predicate (leaf) nodes, return a list of row IDs by calling evaluatePredicate() .
     * For boolean operators, performs set operations:
     * - AND: Intersection of left and right results.
     * - OR: Union of left and right results.
     * - NOT: Complement of the result (assume row IDs from 0 to maxRowId).
     *
     * @param node The current query node.
     * @param maxRowId The maximum row ID (min is assumed to be 0).
     * @return A list of row IDs that satisfy the query.
     */
    public static List<Integer> evaluateQuery(QueryNode node, int maxRowId) {
        // Note: When traversing the parse tree, for each leaf node you must call
        // the evalautePredicate(node) method that is provided.
        // TODO: Implement me!
        
        if(node.left==null && node.right==null)
        {
            //this is leaf node.
            return evaluatePredicate(node);
        }
        else if(node.left==null || node.right==null)
        {
            //this could be only not
            List<Integer> rowids = new ArrayList<>();
            rowids=evaluateQuery(node.left==null ? node.right : node.left,maxRowId);
            rowids.sort(null);
            List<Integer> ans = new ArrayList<>();
            int prev=-1;
            for(int num:rowids)
            {
                for(int i=prev+1;i<num;i++) ans.add(i);
                prev=num;
            }
            for(int i=prev+1;i<=maxRowId;i++) ans.add(i);
            return ans;
        }
        else 
        {
            // System.out.println("evaluating predicate "+node.attribute+" "+node.operator+" "+node.value);
            // System.out.println("evaluating right predicate "+node.right.attribute+" "+node.right.operator+" "+node.value);
            // System.out.println("evaluating right predicate "+node.right.left.attribute+" "+node.right.left.operator+" "+node.right.left.value);


            //only for and, or
            List<Integer> left=evaluateQuery(node.left, maxRowId);
            List<Integer> right=evaluateQuery(node.right, maxRowId);
            if(node.operator==Operator.OR)
            {
                Set<Integer> set=new HashSet<>(left);
                for(int num:right) set.add(num);
                return new ArrayList<>(set);
            }
            else if(node.operator==Operator.AND)
            {
                Set<Integer> set=new HashSet<>(left);
                List<Integer> ans=new ArrayList<>();
                for(int num:right) if(set.contains(num)) ans.add(num);
                return ans;
            }
        }
        return null;
    }


}
