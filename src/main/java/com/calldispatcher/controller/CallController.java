package com.calldispatcher.controller;

import com.calldispatcher.dto.request.CreateCallRequest;
import com.calldispatcher.dto.response.CallResponse;
import com.calldispatcher.dto.response.ImportResultResponse;
import com.calldispatcher.model.CallStatus;
import com.calldispatcher.service.CallService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/calls")
public class CallController {

    private final CallService callService;

    public CallController(CallService callService) {
        this.callService = callService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CallResponse createCall(@Valid @RequestBody CreateCallRequest request) {
        var call = callService.createCall(request.customerName(), request.phoneNumber());
        return CallResponse.from(call);
    }

    @GetMapping
    public List<CallResponse> listCalls(@RequestParam(required = false) CallStatus status) {
        var calls = status != null
                ? callService.getCallsByStatus(status)
                : callService.getAllCalls();
        return calls.stream().map(CallResponse::from).toList();
    }

    @GetMapping("/{id}")
    public CallResponse getCall(@PathVariable String id) {
        return CallResponse.from(callService.getCall(id));
    }

    @GetMapping("/waiting")
    public List<CallResponse> listWaitingCalls() {
        return callService.getCallsByStatus(CallStatus.WAITING).stream()
                .map(CallResponse::from).toList();
    }

    @GetMapping("/active")
    public List<CallResponse> listActiveCalls() {
        return callService.getCallsByStatus(CallStatus.ASSIGNED).stream()
                .map(CallResponse::from).toList();
    }

    @GetMapping("/completed")
    public List<CallResponse> listCompletedCalls() {
        return callService.getCallsByStatus(CallStatus.COMPLETED).stream()
                .map(CallResponse::from).toList();
    }

    @GetMapping(value = "/completed/csv", produces = "text/csv")
    public String exportCompletedCallsCsv() {
        var calls = callService.getCallsByStatus(CallStatus.COMPLETED);
        StringBuilder csv = new StringBuilder();
        csv.append('\uFEFF');
        csv.append("ID,Customer Name,Phone Number,Status,Assigned Agent,Created,Completed\n");
        for (var call : calls) {
            csv.append(String.format("%s,%s,%s,%s,%s,%s,%s\n",
                    escapeCsv(call.getId()),
                    escapeCsv(call.getCustomerName()),
                    escapeCsv(call.getPhoneNumber()),
                    call.getStatus(),
                    call.getAssignedAgentId() != null ? call.getAssignedAgentId() : "",
                    call.getCreatedAt(),
                    call.getCompletedAt() != null ? call.getCompletedAt() : ""));
        }
        return csv.toString();
    }

    /**
     * CSV import için şablon dosyası indir.
     */
    @GetMapping(value = "/import/template", produces = "text/csv")
    public String downloadImportTemplate() {
        return "\uFEFFCustomerName,PhoneNumber\n" +
               "Ahmet Yılmaz,555-1112233\n" +
               "Ayşe Demir,+90 555 444 5566\n" +
               "Mehmet Kaya,555-7778899\n";
    }

    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+?[0-9\\-\\s()]{7,20}$");

    /**
     * Toplu çağrı import — CSV dosyası yükleyerek.
     * CSV formatı: CustomerName,PhoneNumber (başlık satırı opsiyonel)
     */
    @PostMapping("/import")
    public ImportResultResponse importCalls(@RequestParam("file") MultipartFile file) {
        List<String> errors = new ArrayList<>();
        int imported = 0;
        int skipped = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            boolean isFirstLine = true;

            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                // Strip UTF-8 BOM from first line (Excel exports with BOM)
                if (isFirstLine && !line.isEmpty() && line.charAt(0) == '﻿') {
                    line = line.substring(1);
                }

                // Başlık satırını atla
                if (isFirstLine && line.toLowerCase().startsWith("customer")) {
                    isFirstLine = false;
                    continue;
                }
                isFirstLine = false;

                String[] parts = line.split(",", 2);
                if (parts.length < 2) {
                    skipped++;
                    errors.add("Skipped (missing fields): " + line);
                    continue;
                }

                String name = parts[0].trim();
                String phone = parts[1].trim();

                if (name.isEmpty() || phone.isEmpty()) {
                    skipped++;
                    errors.add("Skipped (empty fields): " + line);
                    continue;
                }

                // Validate phone format (same as CreateCallRequest @Pattern)
                if (!PHONE_PATTERN.matcher(phone).matches()) {
                    skipped++;
                    errors.add("Skipped (invalid phone): " + line);
                    continue;
                }

                try {
                    callService.createCall(name, phone);
                    imported++;
                } catch (Exception e) {
                    skipped++;
                    errors.add("Error for '" + name + "': " + e.getMessage());
                }
            }
        } catch (Exception e) {
            errors.add("File read error: " + e.getMessage());
        }

        return new ImportResultResponse(imported, skipped, imported + skipped, errors);
    }

    private String escapeCsv(String value) {
        if (value == null) return "";
        // Prefix formula-injection characters with tab (OWASP recommendation)
        if (!value.isEmpty() && (value.charAt(0) == '=' || value.charAt(0) == '+'
                || value.charAt(0) == '-' || value.charAt(0) == '@')) {
            value = "\t" + value;
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
