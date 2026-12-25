package com.fraud_detection.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.annotation.Value;
import com.fraud_detection.dtos.TransactionRequestDto;



@Component
public class TransactionProducer {

    private final KafkaTemplate<String, TransactionRequestDto> kafka;
    private final String topic;

    TransactionProducer(KafkaTemplate<String, TransactionRequestDto> kafka,
        @Value("${app.kafka.topic}") String topic
    ){
         this.kafka = kafka;
         this.topic = topic;
    }

    public void publish(TransactionRequestDto requestDto){
        try{
         kafka.send(topic, requestDto.customerId(), requestDto)
               .get(5, TimeUnit.SECONDS);
        }catch(InterruptedException e){
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while sending", e);
        }catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Could not send to Kafka", e);
        }
    }

}
