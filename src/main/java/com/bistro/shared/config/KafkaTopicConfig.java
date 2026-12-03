package com.bistro.shared.config;

import com.bistro.shared.utils.Topics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@Profile("!test")
public class KafkaTopicConfig {

    @Bean
    public NewTopic reservationCreatedTopic() {
        return TopicBuilder.name(Topics.RESERVATION_CREATED)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic tableAssignedTopic() {
        return TopicBuilder.name(Topics.TABLE_ASSIGNED)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic reservationConfirmedTopic() {
        return TopicBuilder.name(Topics.RESERVATION_CONFIRMED)
                .partitions(3)
                .replicas(1)
                .build();
    }

}
