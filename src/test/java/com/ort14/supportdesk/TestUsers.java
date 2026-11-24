package com.ort14.supportdesk;

import org.springframework.test.util.ReflectionTestUtils;

import com.ort14.supportdesk.user.Role;
import com.ort14.supportdesk.user.User;

/** Usuarios en memoria para tests unitarios. */
public final class TestUsers {

    private TestUsers() {
    }

    public static User user(long id, Role role) {
        User user = new User(role.name().toLowerCase() + id + "@test.local", role.name() + " " + id, "hash", role);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
