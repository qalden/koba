package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;
import tz.co.kobatrust.identity_group.domain.aggregate.Member;
import tz.co.kobatrust.identity_group.domain.value.Email;
import tz.co.kobatrust.identity_group.domain.value.MemberStatus;
import tz.co.kobatrust.identity_group.domain.value.Role;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Table("members")
public class MemberEntity {
    @Id private UUID id;
    @Column("group_id") private UUID groupId;
    @Column("name") private String name;
    @Column("email") private String email;
    @Column("phone") private String phone;
    @Column("role") private String role;
    @Column("metadata") private String metadata;
    @Column("status") private String status;
    @Column("created_at") private Instant createdAt;
    @Column("updated_at") private Instant updatedAt;

    private static final ObjectMapper objectMapper = new ObjectMapper();

    public MemberEntity() {}

    public MemberEntity(UUID id, UUID groupId, String name, String email, String phone, String role, String metadata, String status, Instant createdAt, Instant updatedAt) {
        this.id = id; this.groupId = groupId; this.name = name; this.email = email;
        this.phone = phone; this.role = role; this.metadata = metadata; this.status = status; this.createdAt = createdAt; this.updatedAt = updatedAt;
    }

    public static MemberEntity fromDomain(Member member) {
        String metadataJson = null;
        try {
            metadataJson = objectMapper.writeValueAsString(member.getMetadata());
        } catch (Exception e) {
            metadataJson = "{}";
        }
        return new MemberEntity(
            member.getId(),
            member.getGroupId(),
            member.getName(),
            member.getEmail().getValue(),
            member.getPhone(),
            member.getRole().getValue(),
            metadataJson,
            member.getStatus().getValue(),
            Instant.now(),
            Instant.now()
        );
    }

    public Member toDomain() {
        Map<String, Object> metadataMap = new HashMap<>();
        try {
            if (metadata != null && !metadata.isEmpty()) {
                metadataMap = objectMapper.readValue(metadata, Map.class);
            }
        } catch (Exception e) {
            metadataMap = new HashMap<>();
        }

        return Member.reconstitute(
            id,
            groupId,
            name,
            Email.of(email),
            phone,
            Role.fromString(role != null ? role : "MEMBER"),
            metadataMap,
            MemberStatus.fromString(status)
        );
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getGroupId() { return groupId; }
    public void setGroupId(UUID groupId) { this.groupId = groupId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getMetadata() { return metadata; }
    public void setMetadata(String metadata) { this.metadata = metadata; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
