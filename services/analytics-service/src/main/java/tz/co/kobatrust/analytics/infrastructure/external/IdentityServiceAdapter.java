package tz.co.kobatrust.analytics.infrastructure.external;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import tz.co.kobatrust.analytics.application.port.IdentityServicePort;

import java.util.UUID;

@Component
public class IdentityServiceAdapter implements IdentityServicePort {

	private static final Logger log = LoggerFactory.getLogger(IdentityServiceAdapter.class);

	private final WebClient webClient;
	private final String identityServiceUrl;

	public IdentityServiceAdapter(
		WebClient webClient,
		@Value("${services.identity.url:http://identity-group-service:8080}") String identityServiceUrl
	) {
		this.webClient = webClient;
		this.identityServiceUrl = identityServiceUrl;
	}

	@Override
	public Mono<MemberData> getMemberById(UUID memberId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching member for memberId: {} [traceId: {}]", memberId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(identityServiceUrl + "/api/members/{memberId}")
				.build(memberId))
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Member not found: " + memberId))
			)
			.bodyToMono(MemberDataDto.class)
			.map(dto -> new MemberData(
				dto.id,
				dto.name,
				dto.email,
				dto.status
			))
			.doOnNext(member -> log.debug("Received member: {}", member.id()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch member from identity-service, returning placeholder", e);
				return Mono.just(new MemberData(memberId, "UNKNOWN", "unknown@placeholder", "SUSPENDED"));
			});
	}

	@Override
	public Flux<MemberData> getMembersByGroupId(UUID groupId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching members for groupId: {} [traceId: {}]", groupId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(identityServiceUrl + "/api/groups/{groupId}/members")
				.build(groupId))
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Group not found: " + groupId))
			)
			.bodyToFlux(MemberDataDto.class)
			.map(dto -> new MemberData(
				dto.id,
				dto.name,
				dto.email,
				dto.status
			))
			.doOnNext(member -> log.debug("Received member: {}", member.id()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch members from identity-service, returning empty flux", e);
				return Flux.empty();
			});
	}

	@Override
	public Mono<GroupData> getGroupById(UUID groupId) {
		String traceId = MDC.get("X-Trace-ID");
		log.debug("Fetching group for groupId: {} [traceId: {}]", groupId, traceId);

		return webClient.get()
			.uri(uriBuilder -> uriBuilder
				.path(identityServiceUrl + "/api/groups/{groupId}")
				.build(groupId))
			.retrieve()
			.onStatus(
				status -> status.equals(HttpStatus.NOT_FOUND),
				response -> Mono.error(new IllegalArgumentException("Group not found: " + groupId))
			)
			.bodyToMono(GroupDataDto.class)
			.map(dto -> new GroupData(
				dto.id,
				dto.name,
				dto.memberCount
			))
			.doOnNext(group -> log.debug("Received group: {}", group.id()))
			.onErrorResume(e -> {
				log.warn("Failed to fetch group from identity-service, returning placeholder", e);
				return Mono.just(new GroupData(groupId, "UNKNOWN", 0));
			});
	}

	// DTOs for deserialization
	private record MemberDataDto(
		UUID id,
		String name,
		String email,
		String status
	) {}

	private record GroupDataDto(
		UUID id,
		String name,
		int memberCount
	) {}
}
