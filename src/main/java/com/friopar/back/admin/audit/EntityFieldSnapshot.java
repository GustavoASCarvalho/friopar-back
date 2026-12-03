package com.friopar.back.admin.audit;

import jakarta.persistence.Id;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class EntityFieldSnapshot {

    private static final Set<String> IGNORED_FIELDS = Set.of("createdAt", "updatedAt", "addedAt");

    private EntityFieldSnapshot() {}

    public static Map<String, Object> capture(Object entity) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Field field : entity.getClass().getDeclaredFields()) {
            if (field.isSynthetic() || Modifier.isStatic(field.getModifiers())) continue;
            if (field.isAnnotationPresent(Id.class)) continue;
            if (IGNORED_FIELDS.contains(field.getName())) continue;
            if (Collection.class.isAssignableFrom(field.getType())) continue;
            field.setAccessible(true);
            try {
                values.put(field.getName(), field.get(entity));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return values;
    }
}
