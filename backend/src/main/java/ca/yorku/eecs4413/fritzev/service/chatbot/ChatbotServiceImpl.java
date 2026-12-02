package ca.yorku.eecs4413.fritzev.service.chatbot; 

import ca.yorku.eecs4413.fritzev.controller.dto.*; 
import ca.yorku.eecs4413.fritzev.dao.*; 
import ca.yorku.eecs4413.fritzev.domain.*; 
import ca.yorku.eecs4413.fritzev.exception.*; 

import java.math.BigDecimal; 
import java.time.*; 
import java.util.*; 
import java.util.stream.Collectors;

import org.springframework.stereotype.Service; 
import org.springframework.transaction.annotation.Transactional;

@Service 
@Transactional(readOnly = true)
public class ChatbotServiceImpl implements ChatbotService { 

    private final VehicleDAO vehicleDAO; 
    private final ca.yorku.eecs4413.fritzev.integration.llm.LlmClient llmClient; 

    public ChatbotServiceImpl(VehicleDAO vehicleDAO, ca.yorku.eecs4413.fritzev.integration.llm.LlmClient llmClient) { 
        this.vehicleDAO = vehicleDAO; 
        this.llmClient = llmClient; 
    } 

    @Override 
    public ChatReplyDto sendMessage(String sessionId, String text) { 
        if (text == null || text.isBlank()) throw new BadRequestException("Message is required");
        String catalog = vehicleDAO.findAll().stream()
                .filter(vehicle -> vehicle.getStatus() == VehicleStatus.AVAILABLE)
                .sorted(Comparator.comparing(Vehicle::getId))
                .map(vehicle -> String.format(Locale.ROOT,
                        "%s %s %d %s %s, %d km range, %s",
                        vehicle.getBrand(), vehicle.getModel(), vehicle.getModelYear(),
                        vehicle.getVehicleCondition(), vehicle.getShape(), vehicle.getRangeKm(),
                        vehicle.getDealPrice() == null ? vehicle.getPrice() : vehicle.getDealPrice()))
                .collect(Collectors.joining("\n"));
        String prompt = """
                You are the Fritz EV marketplace assistant. Answer clearly and only use the catalogue facts below
                when discussing inventory. Do not claim to make a booking, purchase, or account change.
                If the catalogue does not answer the question, direct the customer to the support page.

                Available inventory:
                %s

                Customer question: %s
                """.formatted(catalog, text.trim());
        return new ChatReplyDto(llmClient.complete(prompt), null);
    } 
} 
