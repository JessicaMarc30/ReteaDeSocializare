package utils.observer;

import utils.events.Event;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for objects that announce their changes, without knowing who listens.
 *
 * @param <E> the type of the events
 */
public abstract class Observable<E extends Event> {
    private final List<Observer<E>> observers = new ArrayList<>();

    /**
     * Registers an observer.
     *
     * @param observer the observer to be announced from now on
     */
    public void addObserver(Observer<E> observer) { observers.add(observer); }

    /**
     * Removes an observer.
     *
     * @param observer the observer that no longer wants to be announced
     */
    public void removeObserver(Observer<E> observer) { observers.remove(observer); }

    /**
     * Announces every registered observer.
     *
     * @param event what happened
     */
    protected void notifyObservers(E event) {
        observers.forEach(observer -> observer.update(event));
    }
}