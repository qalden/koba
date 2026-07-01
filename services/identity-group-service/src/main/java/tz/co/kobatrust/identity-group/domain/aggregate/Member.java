package tz.co.kobatrust.identity_group.domain.aggregate;

import tz.co.kobatrust.identity_group.domain.event.DomainEvent;
import tz.co.kobatrust.identity_group.domain.event.MemberCreated;
import tz.co.kobatrust.identity_group.domain.event.MemberAddedToGroup;
import tz.co.kobatrust.identity_group.domain.event.MemberRemovedFromGroup;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;
import tz.co.kobatrust.identity_group.domain.value.Role;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Member {
    private final UUID id;
    private final UUID groupId;
    private final String name;
    private final Email email;
    private final String phone;
    private final Role role;
    private final Map<String, Object> metadata;
    private MemberStatus status;
    private List<DomainEvent> domainEvents;

    private Member(UUID id, UUID groupId, String name, Email email, String phone, Role role, Map<String, Object> metadata, MemberStatus status) {
        this.id = id;
        this.groupId = groupId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.metadata = metadata != null ? new HashMap<>(metadata) : new HashMap<>();
        this.status = status;
        this.domainEvents = new ArrayList<>();
    }

    public static Member create(UUID groupId, String name, Email email, String phone, Role role) {
        if (groupId == null) throw new IllegalArgumentException("Group ID cannot be null");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Member name cannot be null or blank");
        if (email == null) throw new IllegalArgumentException("Email cannot be null");
        if (phone == null) throw new IllegalArgumentException("Phone cannot be null");
        if (role == null) throw new IllegalArgumentException("Role cannot be null");

        UUID id = UUID.randomUUID();
        Member member = new Member(id, groupId, name, email, phone, role, new HashMap<>(), MemberStatus.ACTIVE);
        member.recordEvent(new MemberCreated(id, groupId, name, email.getValue()));
        return member;
    }

    /**
     * Convenience factory for backward compatibility when role is not yet assigned.
     */
    public static Member create(UUID groupId, String name, Email email, String phone) {
        return create(groupId, name, email, phone, Role.MEMBER);
    }

    public static Member reconstitute(UUID id, UUID groupId, String name, Email email, String phone, Role role, Map<String, Object> metadata, MemberStatus status) {
        if (id == null) throw new IllegalArgumentException("Member ID cannot be null");
        if (groupId == null) throw new IllegalArgumentException("Group ID cannot be null");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Member name cannot be null or blank");
        if (email == null) throw new IllegalArgumentException("Email cannot be null");
        if (phone == null) throw new IllegalArgumentException("Phone cannot be null");
        if (role == null) throw new IllegalArgumentException("Role cannot be null");
        if (status == null) throw new IllegalArgumentException("Status cannot be null");

        return new Member(id, groupId, name, email, phone, role, metadata, status);
    }

    public void suspend() {
        if (status == MemberStatus.SUSPENDED) throw new IllegalStateException("Member is already suspended");
        this.status = MemberStatus.SUSPENDED;
    }

    public void activate() {
        if (status == MemberStatus.ACTIVE) throw new IllegalStateException("Member is already active");
        this.status = MemberStatus.ACTIVE;
    }

    public void recordAddedToGroup(UUID groupId) {
        recordEvent(new MemberAddedToGroup(this.id, groupId, this.name, this.email.getValue()));
    }

    public void recordRemovedFromGroup(UUID groupId) {
        recordEvent(new MemberRemovedFromGroup(this.id, groupId, this.name));
    }

    public UUID getId() { return id; }
    public UUID getGroupId() { return groupId; }
    public String getName() { return name; }
    public Email getEmail() { return email; }
    public String getPhone() { return phone; }
    public Role getRole() { return role; }
    public Map<String, Object> getMetadata() { return new HashMap<>(metadata); }
    public MemberStatus getStatus() { return status; }
    public List<DomainEvent> getDomainEvents() { return new ArrayList<>(domainEvents); }
    public void clearDomainEvents() { domainEvents.clear(); }
    private void recordEvent(DomainEvent event) { domainEvents.add(event); }
}
