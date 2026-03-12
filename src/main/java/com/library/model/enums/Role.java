package com.library.model.enums;

/**
 * All roles in the system.
 *
 * STUDENT      — can browse and borrow books
 * TEACHER      — can recommend books, view all students' loans
 * COLLABORATOR — can add/edit books (external contributor)
 * ADMIN        — full access, user management, audit access
 */
public enum Role {
    ROLE_STUDENT,
    ROLE_TEACHER,
    ROLE_COLLABORATOR,
    ROLE_ADMIN
}
