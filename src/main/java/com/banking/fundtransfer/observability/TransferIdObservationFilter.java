package com.banking.fundtransfer.observability;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.kafka.support.micrometer.KafkaRecordReceiverContext;
import org.springframework.kafka.support.micrometer.KafkaRecordSenderContext;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adds the "transferId" (and for REST calls the "userId") as attributes to the spans of Kafka sends and
 * receives and of REST requests, so that Tempo can find all traces of one transfer.
 */
@Component
public class TransferIdObservationFilter implements ObservationFilter {

    private static final String PREFIX = "TXN-";
    private static final int MAX_LENGTH = 60;
    private static final Pattern URL_TRANSFER_ID = Pattern.compile("/api/transfers/(TXN-[A-Za-z0-9]{1,40})");
    private static final Pattern DIGITS = Pattern.compile("\\d{1,18}");

    @Override
    public Observation.Context map(Observation.Context context) {
        if (context instanceof ServerRequestObservationContext server && server.getCarrier() != null) {
            tagRequest(context, server.getCarrier());
            return context;
        }

        String key = null;
        if (context instanceof KafkaRecordReceiverContext receiver && receiver.getCarrier() != null) {
            key = asText(receiver.getCarrier().key());
        } else if (context instanceof KafkaRecordSenderContext sender && sender.getCarrier() != null) {
            key = asText(sender.getCarrier().key());
        }
        if (key != null && key.startsWith(PREFIX) && key.length() <= MAX_LENGTH) {
            context.addHighCardinalityKeyValue(KeyValue.of("transferId", key));
        }
        return context;
    }

    private void tagRequest(Observation.Context context, HttpServletRequest request) {
        String uri = request.getRequestURI();
        if (uri != null) {
            Matcher transfer = URL_TRANSFER_ID.matcher(uri);
            if (transfer.find()) {
                context.addHighCardinalityKeyValue(KeyValue.of("transferId", transfer.group(1)));
            }
        }
        String userId = request.getHeader("X-User-Id");
        if (userId != null && DIGITS.matcher(userId).matches()) {
            context.addHighCardinalityKeyValue(KeyValue.of("userId", userId));
        }
    }

    private static String asText(Object key) {
        return key instanceof String text ? text : null;
    }
}