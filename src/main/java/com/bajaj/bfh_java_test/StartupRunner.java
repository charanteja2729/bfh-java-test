package com.bajaj.bfh_java_test;

import com.bajaj.bfh_java_test.dto.GenerateWebhookRequest;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.Map;

@Component
public class StartupRunner implements CommandLineRunner {

    private static final String NAME = "Badikunchala Charan Teja";
    private static final String REG_NO = "22BCE9820";
    private static final String EMAIL = "charantejabadikunchala@gmail.com";

    private static final String GENERATE_WEBHOOK_URL =
            "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public void run(String... args) {

        System.out.println("=== Starting Bajaj Finserv Health Assignment Application ===");

        GenerateWebhookRequest req =
                new GenerateWebhookRequest(NAME, REG_NO, EMAIL);

        ResponseEntity<Map> response = restTemplate.postForEntity(
                GENERATE_WEBHOOK_URL,
                req,
                Map.class
        );

        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            System.out.println("❌ Failed to generate webhook");
            System.out.println(response);
            return;
        }

        Map<String, Object> body = response.getBody();

        String webhookUrl =
                body.getOrDefault("webhookUrl",
                        body.getOrDefault("webhook", null)).toString();

        String accessToken =
                body.get("accessToken") != null ? body.get("accessToken").toString() : null;

        System.out.println("Webhook URL: " + webhookUrl);
        System.out.println("Access Token: " + accessToken);

        if (webhookUrl == null || accessToken == null) {
            System.out.println("❌ Missing webhookUrl or accessToken in response: " + body);
            return;
        }

        String finalQuery = getSqlForQuestion2();

        System.out.println("=== FINAL SQL QUERY ===");
        System.out.println(finalQuery);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", accessToken);

        Map<String, String> queryMap =
                Collections.singletonMap("finalQuery", finalQuery);

        HttpEntity<Map<String, String>> entity =
                new HttpEntity<>(queryMap, headers);

        ResponseEntity<String> submitResponse =
                restTemplate.postForEntity(webhookUrl, entity, String.class);

        System.out.println("Submission Status: " + submitResponse.getStatusCode());
        System.out.println("Server Response: " + submitResponse.getBody());

        System.out.println("=== Finished Submitting SQL Query ===");
    }

    private String getSqlForQuestion2() {
        return """
                SELECT 
                    d.DEPARTMENT_NAME,
                    t.SALARY,
                    CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS EMPLOYEE_NAME,
                    TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE
                FROM DEPARTMENT d
                JOIN (
                    SELECT 
                        emp.DEPARTMENT,
                        p.EMP_ID,
                        MAX(p.AMOUNT) AS SALARY
                    FROM PAYMENTS p
                    JOIN EMPLOYEE emp ON p.EMP_ID = emp.EMP_ID
                    WHERE DAY(p.PAYMENT_TIME) <> 1
                    GROUP BY emp.DEPARTMENT, p.EMP_ID
                ) t ON d.DEPARTMENT_ID = t.DEPARTMENT
                JOIN EMPLOYEE e ON e.EMP_ID = t.EMP_ID
                ORDER BY d.DEPARTMENT_ID DESC;
                """;
    }
}
