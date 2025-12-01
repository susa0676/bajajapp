    package com.bajaj.bajajapp.runner;

    import com.bajaj.bajajapp.dto.FinalQueryRequest;
    import com.bajaj.bajajapp.dto.GenerateWebhookRequest;
    import com.bajaj.bajajapp.dto.GenerateWebhookResponse;
    import org.slf4j.Logger;
    import org.slf4j.LoggerFactory;
    import org.springframework.boot.CommandLineRunner;
    import org.springframework.http.HttpEntity;
    import org.springframework.http.HttpHeaders;
    import org.springframework.http.MediaType;
    import org.springframework.http.ResponseEntity;
    import org.springframework.stereotype.Component;
    import org.springframework.web.client.RestTemplate;

    @Component
    public class BajajRunner implements CommandLineRunner {

        private static final Logger log = LoggerFactory.getLogger(BajajRunner.class);

        private final RestTemplate restTemplate;

        public BajajRunner(RestTemplate restTemplate) {
            this.restTemplate = restTemplate;
        }

        @Override
        public void run(String... args) {
            log.info("Starting Bajaj Hiring Flow...");

            GenerateWebhookResponse response = generateWebhook();

            if (response == null || response.getWebhook() == null || response.getAccessToken() == null) {
                log.error("Failed to receive webhook or accessToken from generateWebhook API");
                return;
            }

            String webhookUrl = response.getWebhook();
            String accessToken = response.getAccessToken();

            String finalQuery = buildFinalQueryForQuestion2();
            log.info("Final SQL Query for Question 2:\n{}", finalQuery);

            submitFinalQuery(webhookUrl, accessToken, finalQuery);
        }

        private GenerateWebhookResponse generateWebhook() {
            String url = "https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA";

            GenerateWebhookRequest reqBody = new GenerateWebhookRequest();
            reqBody.setName("Sudharsanan G");
            reqBody.setRegNo("22BIT0676");
            reqBody.setEmail("gganapathi711@gmail.com");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<GenerateWebhookRequest> entity = new HttpEntity<>(reqBody, headers);

            try {
                ResponseEntity<GenerateWebhookResponse> resp =
                        restTemplate.postForEntity(url, entity, GenerateWebhookResponse.class);
                GenerateWebhookResponse body = resp.getBody();
                if (body != null) {
                    log.info("Received webhook: {}", body.getWebhook());
                    log.info("Received accessToken: {}", body.getAccessToken());
                }
                return body;
            } catch (Exception e) {
                log.error("Error calling generateWebhook API", e);
                return null;
            }
        }

        private String buildFinalQueryForQuestion2() {
    String query =
            "WITH high_earners AS (\n" +
            "    SELECT DISTINCT\n" +
            "        e.EMP_ID,\n" +
            "        e.FIRST_NAME,\n" +
            "        e.LAST_NAME,\n" +
            "        e.DOB,\n" +
            "        e.DEPARTMENT,\n" +
            "        TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE\n" +
            "    FROM EMPLOYEE e\n" +
            "    JOIN PAYMENTS p\n" +
            "        ON p.EMP_ID = e.EMP_ID\n" +
            "    WHERE p.AMOUNT > 70000\n" +
            "),\n" +
            "dept_stats AS (\n" +
            "    SELECT\n" +
            "        d.DEPARTMENT_ID,\n" +
            "        d.DEPARTMENT_NAME,\n" +
            "        AVG(h.AGE) AS AVERAGE_AGE\n" +
            "    FROM DEPARTMENT d\n" +
            "    JOIN high_earners h\n" +
            "        ON h.DEPARTMENT = d.DEPARTMENT_ID\n" +
            "    GROUP BY d.DEPARTMENT_ID, d.DEPARTMENT_NAME\n" +
            ")\n" +
            "SELECT\n" +
            "    ds.DEPARTMENT_NAME,\n" +
            "    ds.AVERAGE_AGE,\n" +
            "    (\n" +
            "        SELECT GROUP_CONCAT(full_name ORDER BY full_name SEPARATOR ', ')\n" +
            "        FROM (\n" +
            "            SELECT DISTINCT\n" +
            "                CONCAT(h2.FIRST_NAME, ' ', h2.LAST_NAME) AS full_name\n" +
            "            FROM high_earners h2\n" +
            "            WHERE h2.DEPARTMENT = ds.DEPARTMENT_ID\n" +
            "            ORDER BY full_name\n" +
            "            LIMIT 10\n" +
            "        ) t\n" +
            "    ) AS EMPLOYEE_LIST\n" +
            "FROM dept_stats ds\n" +
            "ORDER BY ds.DEPARTMENT_ID DESC;";
    return query;
}


        private void submitFinalQuery(String webhookUrl, String accessToken, String finalQuery) {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", accessToken); // As per problem statement

            FinalQueryRequest body = new FinalQueryRequest(finalQuery);

            HttpEntity<FinalQueryRequest> entity = new HttpEntity<>(body, headers);

            try {
                ResponseEntity<String> resp =
                        restTemplate.postForEntity(webhookUrl, entity, String.class);
                log.info("Webhook response status: {}", resp.getStatusCode());
                log.info("Webhook response body: {}", resp.getBody());
            } catch (Exception e) {
                log.error("Error posting finalQuery to webhook", e);
            }
        }
    }
