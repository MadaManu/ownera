package io.github.madamanu.ownable.core.owner;

import java.util.Objects;

/**
 * Represents the current authenticated user (owner) in the authorization context.
 */
public class SubjectContext {

    private final String subjectId;
    private final String subjectName;

    public SubjectContext(String subjectId, String subjectName) {
        this.subjectId = OwnerId.normalize(subjectId);
        this.subjectName = subjectName;
    }

    public SubjectContext(String subjectId) {
        this(subjectId, null);
    }

    public SubjectContext(Object subjectId, String subjectName) {
        this(OwnerId.normalize(subjectId), subjectName);
    }

    public SubjectContext(Object subjectId) {
        this(subjectId, null);
    }

    public String getSubjectId() {
        return subjectId;
    }

    public String getSubjectName() {
        return subjectName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SubjectContext that = (SubjectContext) o;
        return Objects.equals(subjectId, that.subjectId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(subjectId);
    }

    @Override
    public String toString() {
        return "OwnershipContext{" +
                "ownerId=" + subjectId +
                ", ownerName='" + subjectName + '\'' +
                '}';
    }
}

