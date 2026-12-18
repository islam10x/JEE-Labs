package com.example.lab2jee.messaging;

import jakarta.annotation.Resource;
import jakarta.ejb.ActivationConfigProperty;
import jakarta.ejb.MessageDriven;
import jakarta.enterprise.concurrent.ManagedExecutorDefinition;
import jakarta.enterprise.concurrent.ManagedExecutorService;
import jakarta.jms.JMSDestinationDefinition;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.MessageListener;

import java.util.logging.Logger;

@JMSDestinationDefinition(
        name = LoanEventListener.QUEUE,
        interfaceName = "jakarta.jms.Queue",
        destinationName = "LoanQueue")
@ManagedExecutorDefinition(name = "java:app/concurrent/EmailExecutor", virtual = true)
@MessageDriven(activationConfig = {
        @ActivationConfigProperty(propertyName = "destinationLookup", propertyValue = LoanEventListener.QUEUE),
        @ActivationConfigProperty(propertyName = "destinationType", propertyValue = "jakarta.jms.Queue")
})
public class LoanEventListener implements MessageListener {
    public static final String QUEUE = "java:/jms/queue/LoanQueue";
    private static final Logger LOG = Logger.getLogger(LoanEventListener.class.getName());

    @Resource(lookup = "java:app/concurrent/EmailExecutor")
    ManagedExecutorService executor;

    @Override
    public void onMessage(Message message) {
        try {
            String text = message.getBody(String.class);
            LOG.info("received: " + text);
            executor.submit(() -> sendFakeEmail(text));
        } catch (JMSException e) {
            LOG.warning("could not read message: " + e.getMessage());
        }
    }

    // pretend to call a slow e-mail server, on a virtual thread
    private void sendFakeEmail(String text) {
        try {
            Thread.sleep(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        LOG.info("e-mail sent for [" + text + "], isVirtual() = " + Thread.currentThread().isVirtual());
    }
}
