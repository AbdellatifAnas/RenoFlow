package com.aibusiness;

import java.time.Instant;
import java.util.UUID;

public class LeadToolTest {

    public static void main(String[] args) throws Exception {

        LeadService leadService = new LeadService();

        Lead lead = new Lead(
                UUID.randomUUID().toString(),
                "Anas",
                "$10,000",
                "Kitchen renovation",
                Instant.now().toString()
        );

        System.out.println(
                "Lead saved at: "
                        + leadService.saveLead(lead)
        );
    }
}