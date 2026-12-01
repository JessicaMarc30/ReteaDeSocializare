package utils.events;

/**
 * Sent by a service after it changed the stored data.
 *
 * @param type the kind of change
 */
public record EntityChangeEvent(ChangeEventType type) implements Event {
}