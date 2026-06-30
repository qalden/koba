package tz.co.kobatrust.analytics.application.port;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface IdentityServicePort {

	record MemberData(
		UUID id,
		String name,
		String email,
		String status // ACTIVE, SUSPENDED
	) {}

	record GroupData(
		UUID id,
		String name,
		int memberCount
	) {}

	Mono<MemberData> getMemberById(UUID memberId);

	Flux<MemberData> getMembersByGroupId(UUID groupId);

	Mono<GroupData> getGroupById(UUID groupId);
}
