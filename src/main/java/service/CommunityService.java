package service;

import domain.Friendship;
import domain.User;
import repository.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Communities = the connected components of the network graph
 * (users are nodes, friendships are edges).
 */
public class CommunityService {
    private final Repository<Integer, User> userRepository;
    private final Repository<Integer, Friendship> friendshipRepository;

    /**
     * @param userRepository the user repository
     * @param friendshipRepository the friendship repository
     */
    public CommunityService(Repository<Integer, User> userRepository, Repository<Integer, Friendship> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
    }


    /** @return the number of communities (connected components) */
    public int numberOfCommunities() {
        return connectedComponents(buildGraph()).size();
    }


    /** @return the community that contains the longest path (empty if there are no users) */
    public List<User> mostSociableCommunity() {
        Map<Integer, List<Integer>> graph = buildGraph();
        return connectedComponents(graph).stream()
                .max(Comparator.comparingInt(
                        (List<Integer> c) -> longestPathInComponent(c, graph)))
                .map(this::toUsers)
                .orElse(new ArrayList<>());
    }


    /** @return all the communities, each as a list of users */
    public List<List<User>> getCommunities() {
        return connectedComponents(buildGraph()).stream()
                .map(this::toUsers)
                .collect(Collectors.toList());
    }


    /** @return the length (number of edges) of the longest path in the network */
    public int longestPathLength() {
        Map<Integer, List<Integer>> graph = buildGraph();
        return connectedComponents(graph).stream()
                .mapToInt(component -> longestPathInComponent(component, graph))
                .max().orElse(0);
    }

    // helper methods

    /**
     * Builds the adjacency lists of the network graph. Every user starts with an empty list
     * (so users without friends also appear); each friendship links both directions.
     * @return the adjacency lists, by user ID
     */
    private Map<Integer, List<Integer>> buildGraph() {
        Map<Integer, List<Integer>> graph = userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getID, user -> new ArrayList<>()));
        friendshipRepository.findAll().stream()
                .filter(f -> graph.containsKey(f.getUser1Id()) && graph.containsKey(f.getUser2Id()))
                .forEach(f -> {
                    graph.get(f.getUser1Id()).add(f.getUser2Id());
                    graph.get(f.getUser2Id()).add(f.getUser1Id());
                });
        return graph;
    }


    /**
     * Depth-first search from a node; adds every reached node to the component.
     * @param node the current node
     * @param graph the adjacency lists
     * @param visited the nodes already visited
     * @param component the component being built
     */
    private void dfs(Integer node, Map<Integer, List<Integer>> graph,
                     Set<Integer> visited, List<Integer> component) {
        visited.add(node);
        component.add(node);
        graph.get(node).stream()
                .filter(next -> !visited.contains(next))
                .forEach(next -> dfs(next, graph, visited, component));
    }


    /**
     * Backtracking: the longest simple path that starts from the given node.
     * @param node the starting node
     * @param graph the adjacency lists
     * @param onPath the nodes already on the current path
     * @return the number of edges of the longest simple path from node
     */
    private int longestPathFrom(Integer node, Map<Integer, List<Integer>> graph, Set<Integer> onPath) {
        onPath.add(node);
        int max = graph.get(node).stream()
                .filter(next -> !onPath.contains(next))
                .mapToInt(next -> 1 + longestPathFrom(next, graph, onPath))
                .max().orElse(0);
        onPath.remove(node);
        return max;
    }


    /** @return the length of the longest simple path in a component */
    private int longestPathInComponent(List<Integer> component, Map<Integer, List<Integer>> graph) {
        return component.stream()
                .mapToInt(start -> longestPathFrom(start, graph, new HashSet<>()))
                .max().orElse(0);
    }


    /** @return the users with the given IDs */
    private List<User> toUsers(List<Integer> ids) {
        return ids.stream()
                .map(userRepository::findOne)
                .collect(Collectors.toCollection(ArrayList::new));
    }


    /** Splits the graph into connected components using DFS. */
    private List<List<Integer>> connectedComponents(Map<Integer, List<Integer>> graph) {
        List<List<Integer>> components = new ArrayList<>();
        Set<Integer> visited = new HashSet<>();
        graph.keySet().stream()
                .filter(node -> !visited.contains(node))
                .forEach(node -> {
                    List<Integer> component = new ArrayList<>();
                    dfs(node, graph, visited, component);
                    components.add(component);
                });
        return components;
    }
}