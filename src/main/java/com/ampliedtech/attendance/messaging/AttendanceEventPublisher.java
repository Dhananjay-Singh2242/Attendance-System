package com.ampliedtech.attendance.messaging;

import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.ampliedtech.attendance.config.RabbitMqConfig;
import com.ampliedtech.attendance.logging.LoggingConstants;

@Component
public class AttendanceEventPublisher {
private final RabbitTemplate rabbitTemplate;
public AttendanceEventPublisher(RabbitTemplate rabbitTemplate){
    this.rabbitTemplate = rabbitTemplate;
}

public void publish(AttendanceEvent event){
    // Carry the request id so consumer logs can be correlated with the originating HTTP call
    String requestId = MDC.get(LoggingConstants.MDC_REQUEST_ID);
    rabbitTemplate.convertAndSend(
        RabbitMqConfig.EXCHANGE,
        "",
        event,
        message -> {
            if (requestId != null) {
                message.getMessageProperties().setHeader(LoggingConstants.REQUEST_ID_HEADER, requestId);
            }
            return message;
        }
    );
}
}
