package dev.xtoy.common.algorithm.structure;

/**
 * Trie 前缀树
 */
public class XTrie {
    static class Node {
        Node() {
            this.children = new Node[26];
            this.isEnd = false;
        }

        final Node[] children;

        boolean isEnd;
    }

    private final Node root;

    public XTrie() {
        this.root = new Node();
    }

    public void insert(String word) {
        if (word == null || word.isEmpty()) {
            throw new IllegalArgumentException();
        }

        Node p = root;
        int len = word.length();
        for (int i = 0; i < len; i++) {
            char ch = word.charAt(i);
            int charIndex = getIndex(ch);
            Node child = p.children[charIndex];
            if (child == null) {
                child = new Node();
                p.children[charIndex] = child;
            }
            p = child;
        }
        p.isEnd = true;
    }

    public boolean search(String word) {
        if (word == null || word.isEmpty()) {
            return false;
        }

        Node p = searchNode(word);
        return p != null && p.isEnd;
    }

    public boolean startsWith(String prefix) {
        if (prefix == null || prefix.isEmpty()) {
            return false;
        }

        Node p = searchNode(prefix);
        return p != null;
    }

    private Node searchNode(String prefix) {
        Node p = root;
        int len = prefix.length();
        for (int i = 0; i < len; i++) {
            char ch = prefix.charAt(i);
            int charIndex = getIndex(ch);
            Node child = p.children[charIndex];
            if (child == null) {
                return null;
            }
            p = child;
        }
        return p;
    }

    private int getIndex(char ch) {
        return ch - 'a';
    }
}
