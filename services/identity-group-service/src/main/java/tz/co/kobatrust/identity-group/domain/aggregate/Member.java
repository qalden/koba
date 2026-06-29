package tz.co.kobatrust.identity_group.domain.aggregate;

import tz.co.kobatrust.identity_group.domain.event.DomainEvent;
import tz.co.kobatrust.identity_group.domain.event.MemberCreated;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Member {
    private final UUID id;
    private final UUID groupId;
    private final String name;
    private final Email email;
    private final String phone;
    private MemberStatus status;
    private List<DomainEvent> domainEvents;

    private Member(UUID id, UUID groupId, String name, Email email, String phone, MemberStatus status) {
        this.id = id;
        this.groupId = groupId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.status = status;
        this.domainEvents = new ArrayList<>();
    }

    public static Member create(UUID groupId, String name, Email email, String phone) {
        if (groupId == null) throw new IllegalArgumentException("Group ID cannot be null");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Member name cannot be null or blank");
        if (email == null) throw new IllegalArgumentException("Email cannot be null");
        if (phone == null) throw new IllegalArgumentException("Phone cannot be null");

        UUID id = UUID.randomUUID();
        Member member = new Member(id, groupId, name, email, phone, MemberStatus.ACTIVE);
        member.recordEvent(new MemberCreated(id, groupId, name, email.getValue()));
        return member;
    }

    public static Member reconstitute(UUID id, UUID groupId, String name, Email email, String phone, MemberStatus status) {
        if (id == null) throw new IllegalArgumentException("Member ID cannot be null");
        if (groupId == null) throw new IllegalArgumentException("Group ID cannot be null");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Member name cannot be null or blank");
        if (email == null) throw new IllegalArgumentException("Email cannot be null");
        if (phone == null) throw new IllegalArgumentException("Phone cannot be null");
        if (status == null) throw new IllegalArgumentException("Status cannot be null");

        return new Member(id, groupId, name, email, phone, status);
    }

    public void suspend() {
        if (status == MemberStatus.SUSPENDED) throw new IllegalStateException("Member is already suspended");
        this.status = MemberStatus.SUSPENDED;
    }

    public void activate() {
        if (status == MemberStatus.ACTIVE) throw new IllegalStateException("Member is already active");
        this.status = MemberStatus.ACTIVE;
    }

    public UUID getId() { return id; }
    public UUID getGroupId() { return groupId; }
    public String getName() { return name; }
    public Email getEmail() { return email; }
    public String getPhone() { return phone; }
    public MemberStatus getStatus() { return status; }
    public List<DomainEvent> getDomainEvents() { return new ArrayList<>(domainEvents); }
    public void clearDomainEvents() { domainEvents.clear(); }
    private void recordEvent(DomainEvent event) { domainEvents.add(event); }
}
