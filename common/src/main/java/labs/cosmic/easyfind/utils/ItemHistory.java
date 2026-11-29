package labs.cosmic.easyfind.utils;

import com.google.common.collect.EvictingQueue;
import net.minecraft.world.item.Item;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Queue;

public class ItemHistory {
    private final Queue<Item> history;

    public ItemHistory(int maxSize) {
        this.history = EvictingQueue.create(maxSize);
    }

    public void push(Item element) {
        // move to most recent
        history.remove(element);
        history.add(element);
    }

    // most recent first
    public Queue<Item> getItemHistory() {
        Deque<Item> reversed = new ArrayDeque<>();
        history.forEach(reversed::addFirst);
        return reversed;
    }
}
