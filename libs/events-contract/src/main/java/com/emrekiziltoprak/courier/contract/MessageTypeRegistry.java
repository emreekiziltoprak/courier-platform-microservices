package com.emrekiziltoprak.courier.contract;

import java.util.*;

//event store
public final class MessageTypeRegistry {
    private final Map<String, Class<? extends Message>> types = new HashMap<>();

    //add to list
    public MessageTypeRegistry(List<Class<? extends Message>> messageClasses) {
        Objects.requireNonNull(messageClasses, "messageClasses cant be null");
        for (Class<? extends Message> _class : messageClasses) {
            MessageType annotation = _class.getAnnotation(MessageType.class);

            if (annotation == null) {
                throw new IllegalArgumentException(_class.getName() + "has no @MessageType");
            }

            if (annotation.name() != null && (types.putIfAbsent(annotation.name(), _class) != null)) {
                throw new IllegalStateException("value already exists!");
            }
        }
    }

    //resolve string event name to related java object event implementation
    //runs when consumer deserialize the message to specify the type of message
    public Class<? extends Message> resolve(String eventName) {
        Objects.requireNonNull(eventName, "eventName cant be null");
        Class<? extends Message> event = types.get(eventName);

        if (event != null) {
            return event;
        } else {
            throw new IllegalArgumentException("event cant be found: " + eventName);
        }
    }

    public Optional<Class<? extends Message>> find(String eventName) {
        Objects.requireNonNull(eventName, "eventName cant be null");
        Class<? extends Message> event = types.get(eventName);
        return Optional.ofNullable(event);
    }
}
