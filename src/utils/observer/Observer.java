package utils.observer;

import utils.events.Event;

/**
 * Wants to be told when something changes.
 *
 * @param <E> the type of the events
 */
public interface Observer<E extends Event> {

    /**
     * Called by the observable after a change.
     *
     * @param event what happened
     */
    void update(E event);
}