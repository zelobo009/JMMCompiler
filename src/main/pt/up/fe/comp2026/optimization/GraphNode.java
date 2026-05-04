package pt.up.fe.comp2026.optimization;

import java.util.HashSet;
import java.util.Set;

public class GraphNode {

    private String varName;
    private Set<GraphNode> neighbours = new HashSet<>();
    private Integer register = null;


    public GraphNode(String name){
        this.varName = name;
    }

    public Integer getRegister() {
        return register;
    }

    public void setRegister(Integer register) {
        this.register = register;
    }

    public Set<GraphNode> getNeighbours() {
        return neighbours;
    }

    public void addNeighbours(GraphNode n){
        neighbours.add(n);
    }

    public String getVarName() {
        return varName;
    }
}
