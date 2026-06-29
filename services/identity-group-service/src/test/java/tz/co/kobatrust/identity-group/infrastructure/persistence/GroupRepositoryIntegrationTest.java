package tz.co.kobatrust.identity_group.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.r2dbc.DataR2dbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.test.StepVerifier;
import tz.co.kobatrust.identity_group.domain.aggregate.Group;
import tz.co.kobatrust.identity_group.infrastructure.messaging.NoOpEventPublisher;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@DataR2dbcTest
@Import({GroupRepositoryImpl.class, NoOpEventPublisher.class})
public class GroupRepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Autowired
    private GroupRepositoryImpl groupRepository;

    @Test
    public void saveGroupPersistsSuccessfully() {
        Group group = Group.create(
            "Test Group",
            BigDecimal.valueOf(50_000),
            BigDecimal.valueOf(5.0),
            BigDecimal.valueOf(2.0),
            30,
            BigDecimal.valueOf(500_000)
        );

        StepVerifier.create(groupRepository.save(group))
            .expectComplete()
            .verify();
    }

    @Test
    public void findByIdRetrievesSavedGroup() {
        Group group = Group.create(
            "WANA Trust Fund",
            BigDecimal.valueOf(100_000),
            BigDecimal.valueOf(5.0),
            BigDecimal.valueOf(1.5),
            30,
            BigDecimal.valueOf(1_000_000)
        );
        UUID groupId = group.getId();

        StepVerifier.create(groupRepository.save(group)
            .then(groupRepository.findById(groupId)))
            .assertNext(retrieved -> {
                assertThat(retrieved).isNotNull();
                assertThat(retrieved.getName()).isEqualTo("WANA Trust Fund");
                assertThat(retrieved.getLoanLimit()).isEqualByComparingTo(BigDecimal.valueOf(1_000_000));
            })
            .verifyComplete();
    }

    @Test
    public void groupFieldsPersistCorrectly() {
        BigDecimal loanLimit = BigDecimal.valueOf(750_000);
        BigDecimal contribution = BigDecimal.valueOf(75_000);
        BigDecimal interest = BigDecimal.valueOf(5.0);
        BigDecimal penalty = BigDecimal.valueOf(3.0);

        Group group = Group.create("Test Group 2", contribution, interest, penalty, 30, loanLimit);
        UUID groupId = group.getId();

        StepVerifier.create(groupRepository.save(group)
            .then(groupRepository.findById(groupId)))
            .assertNext(retrieved -> {
                assertThat(retrieved.getLoanLimit()).isEqualByComparingTo(loanLimit);
                assertThat(retrieved.getContributionAmount()).isEqualByComparingTo(contribution);
                assertThat(retrieved.getInterestRatePercent()).isEqualByComparingTo(interest);
                assertThat(retrieved.getPenaltyPercentPerCycle()).isEqualByComparingTo(penalty);
            })
            .verifyComplete();
    }

    @Test
    public void multipleGroupsCanBeSavedAndRetrieved() {
        Group group1 = Group.create("Group 1", BigDecimal.valueOf(50_000), BigDecimal.valueOf(5.0), BigDecimal.valueOf(2.0), 30, BigDecimal.valueOf(500_000));
        Group group2 = Group.create("Group 2", BigDecimal.valueOf(100_000), BigDecimal.valueOf(6.0), BigDecimal.valueOf(3.0), 30, BigDecimal.valueOf(1_000_000));

        StepVerifier.create(groupRepository.save(group1)
            .then(groupRepository.save(group2))
            .then(groupRepository.findById(group1.getId())))
            .assertNext(retrieved -> assertThat(retrieved.getName()).isEqualTo("Group 1"))
            .verifyComplete();
    }

    @Test
    public void findByNameRetrievesGroupByName() {
        String groupName = "Unique Group Name";
        Group group = Group.create(groupName, BigDecimal.valueOf(50_000), BigDecimal.valueOf(5.0), BigDecimal.valueOf(2.0), 30, BigDecimal.valueOf(500_000));

        StepVerifier.create(groupRepository.save(group)
            .then(groupRepository.findByName(groupName)))
            .assertNext(retrieved -> {
                assertThat(retrieved).isNotNull();
                assertThat(retrieved.getName()).isEqualTo(groupName);
            })
            .verifyComplete();
    }
}
