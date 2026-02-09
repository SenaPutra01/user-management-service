package senadev.usermanagement.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import senadev.usermanagement.config.RabbitMqConfig;
import senadev.usermanagement.entity.User;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class EventPublisher {

    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper = new ObjectMapper();

    public EventPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    public void publish(User user, UUID createdBy) {
        try {
            Map<String, Object> event = new HashMap<>();
            event.put("eventId", UUID.randomUUID().toString());
            event.put("eventType", "user_registration");
            event.put("createdAt", LocalDateTime.now().toString());
            event.put("createdBy", createdBy.toString());

            Map<String, Object> data = new HashMap<>();
            data.put("id", user.getId().toString());
            data.put("fullName", user.getFullName());
            data.put("email", user.getEmail());
            data.put("roleId", user.getRole().getId());

            event.put("data", data);

            String payload = mapper.writeValueAsString(event);
            System.out.println(
                    "[EventPublisher] Publishing to RabbitMQ - Exchange: " + RabbitMqConfig.USER_EVENTS_EXCHANGE);
            System.out.println("[EventPublisher] Payload: " + payload);

            rabbit.convertAndSend(RabbitMqConfig.USER_EVENTS_EXCHANGE, RabbitMqConfig.USER_EVENTS_ROUTING_KEY, payload);
            System.out.println("[EventPublisher] Event berhasil di-publish ke RabbitMQ");
        } catch (Exception e) {
            System.err.println("[EventPublisher] Error saat publish event: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
