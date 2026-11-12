package service;

import domain.Friendship;
import domain.User;
import repository.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
        List<Integer> best = new ArrayList<>();
        int bestLength = -1;
        for (List<Integer> component : connectedComponents(graph)) {
            int length = longestPathInComponent(component, graph);
            if (length > bestLength) {
                bestLength = length;
                best = component;
            }
        }
        return toUsers(best);
    }

    /** @return all the communities, each as a list of users */
    public List<List<User>> getCommunities() {
        List<List<User>> result = new ArrayList<>();
        for (List<Integer> component : connectedComponents(buildGraph())) {
            result.add(toUsers(component));
        }
        return result;
    }

    /** @return the length (number of edges) of the longest path in the network */
    public int longestPathLength() {
        Map<Integer, List<Integer>> graph = buildGraph();
        int bestLength = 0;
        for (List<Integer> component : connectedComponents(graph)) {
            bestLength = Math.max(bestLength, longestPathInComponent(component, graph));
        }
        return bestLength;
    }

    // helper methods

    /**
     * Builds the adjacency lists of the network graph. Every user starts with an empty list
     * (so users without friends also appear); then, for each friendship, each user is added
     * to the other's list, because friendship goes both ways.
     */
    private Map<Integer, List<Integer>> buildGraph() {
        Map<Integer, List<Integer>> graph = new HashMap<>();
        for (User u : userRepository.findAll()) {
            graph.put(u.getID(), new ArrayList<Integer>());
        }
        for (Friendship f : friendshipRepository.findAll()) {
            Integer a = f.getUser1Id();
            Integer b = f.getUser2Id();
            if (graph.containsKey(a) && graph.containsKey(b)) {
                graph.get(a).add(b);
                graph.get(b).add(a);
            }
        }
        return graph;
    }

    /** Depth-first search from node; adds every reached node to component. */
    private void dfs(Integer node, Map<Integer, List<Integer>> graph,
                     Set<Integer> visited, List<Integer> component) {
        visited.add(node);
        component.add(node);
        for (Integer next : graph.get(node)) {
            if (!visited.contains(next)) {
                dfs(next, graph, visited, component);
            }
        }
    }

    /** Backtracking: the longest simple path that starts from the given node. */
    private int longestPathFrom(Integer node, Map<Integer, List<Integer>> graph, Set<Integer> onPath) {
        onPath.add(node);
        int max = 0;
        for (Integer next : graph.get(node)) {
            if (!onPath.contains(next)) {
                max = Math.max(max, 1 + longestPathFrom(next, graph, onPath));
            }
        }
        onPath.remove(node);
        return max;
    }

    /** The longest simple path in a component. */
    private int longestPathInComponent(List<Integer> component, Map<Integer, List<Integer>> graph) {
        int max = 0;
        for (Integer start : component) {
            max = Math.max(max, longestPathFrom(start, graph, new HashSet<Integer>()));
        }
        return max;
    }

    /** Converts a list of IDs into a list of users. */
    private List<User> toUsers(List<Integer> ids) {
        List<User> users = new ArrayList<>();
        for (Integer id : ids) {
            users.add(userRepository.findOne(id));
        }
        return users;
    }

    /** Splits the graph into connected components using DFS. */
    private List<List<Integer>> connectedComponents(Map<Integer, List<Integer>> graph) {
        List<List<Integer>> components = new ArrayList<>();
        Set<Integer> visited = new HashSet<>();
        for (Integer node : graph.keySet()) {
            if (!visited.contains(node)) {
                List<Integer> component = new ArrayList<>();
                dfs(node, graph, visited, component);
                components.add(component);
            }
        }
        return components;
    }
}