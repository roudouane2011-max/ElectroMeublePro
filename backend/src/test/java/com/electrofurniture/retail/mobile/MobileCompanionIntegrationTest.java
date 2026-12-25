package com.electrofurniture.retail.mobile;

import com.electrofurniture.retail.approvals.dto.ApprovalDtos.*;
import com.electrofurniture.retail.auth.AuthDtos.LoginRequest;
import com.electrofurniture.retail.devices.dto.DeviceDtos.*;
import com.electrofurniture.retail.stores.controller.SetupController.SetupRequest;
import com.electrofurniture.retail.stores.entity.Store;
import com.electrofurniture.retail.stores.repository.StoreRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MobileCompanionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StoreRepository storeRepository;

    private static String adminToken;
    private static String storeId;
    private static String pairingCode;
    private static UUID pairedDeviceId;
    private static UUID approvalId;

    @Test
    @Order(1)
    void step1_ensureStoreAndLogin() throws Exception {
        Store store = storeRepository.findAll().stream().findFirst().orElse(null);
        if (store == null) {
            SetupRequest setupReq = new SetupRequest();
            setupReq.setStoreName("Mobile Test Store");
            setupReq.setAdminUsername("admin");
            setupReq.setAdminPassword("admin123!");
            setupReq.setAdminFullName("Admin User");

            String res = mockMvc.perform(post("/api/v1/setup/initialize")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(setupReq)))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            storeId = objectMapper.readTree(res).get("storeId").asText();
        } else {
            storeId = store.getId().toString();
        }

        LoginRequest loginReq = new LoginRequest();
        loginReq.setStoreId(storeId);
        loginReq.setUsername("admin");
        loginReq.setPassword("admin123!");

        String loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = objectMapper.readTree(loginRes);
        adminToken = root.path("accessToken").asText();

        assertThat(adminToken).isNotBlank();
        assertThat(storeId).isNotBlank();
    }

    @Test
    @Order(2)
    void step2_versionEndpoint() throws Exception {
        String resp = mockMvc.perform(get("/api/v1/version"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode node = objectMapper.readTree(resp);
        assertThat(node.path("appVersion").asText()).isEqualTo("1.0.0");
        assertThat(node.path("minMobileVersion").asText()).isEqualTo("1.0.0");
        assertThat(node.path("environment").asText()).isEqualTo("LOCAL_LAN");
    }

    @Test
    @Order(3)
    void step3_authMeEnriched() throws Exception {
        String resp = mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode node = objectMapper.readTree(resp);
        assertThat(node.path("permissions")).isNotNull();
        assertThat(node.path("enabledModules")).isNotNull();
        assertThat(node.path("roles")).isNotNull();
    }

    @Test
    @Order(4)
    void step4_generatePairingCodeAndPairDevice() throws Exception {
        // 1. Generate QR pairing code
        String genResp = mockMvc.perform(post("/api/v1/devices/pairing-code?serverUrl=http://192.168.1.50:8085")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        PairingCodeResponse pairing = objectMapper.readValue(genResp, PairingCodeResponse.class);
        pairingCode = pairing.getPairingCode();
        assertThat(pairingCode).isNotBlank();
        assertThat(pairing.getServerUrl()).isEqualTo("http://192.168.1.50:8085");

        // 2. Mobile device claims pairing code (publicly)
        PairDeviceRequest pairReq = PairDeviceRequest.builder()
                .pairingCode(pairingCode)
                .deviceId("MOB-TEST-" + UUID.randomUUID())
                .deviceName("Pixel 8 Pro Tester")
                .platform("ANDROID")
                .model("Pixel 8 Pro")
                .appVersion("1.0.0")
                .deviceFingerprint("fp-test-xyz")
                .build();

        String pairResp = mockMvc.perform(post("/api/v1/devices/pair")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pairReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        DeviceResponse dev = objectMapper.readValue(pairResp, DeviceResponse.class);
        pairedDeviceId = dev.getId();
        assertThat(dev.getDeviceName()).isEqualTo("Pixel 8 Pro Tester");
        assertThat(dev.isActive()).isTrue();
        assertThat(dev.isRevoked()).isFalse();

        // 3. Revoke device
        RevokeDeviceRequest revokeReq = RevokeDeviceRequest.builder()
                .reason("Test revocation")
                .build();

        String revResp = mockMvc.perform(post("/api/v1/devices/" + pairedDeviceId + "/revoke")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(revokeReq)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        DeviceResponse revokedDev = objectMapper.readValue(revResp, DeviceResponse.class);
        assertThat(revokedDev.isActive()).isFalse();
        assertThat(revokedDev.isRevoked()).isTrue();
    }

    @Test
    @Order(5)
    void step5_approvalsWorkflow() throws Exception {
        String idempotencyKey = "IDEM-TEST-" + UUID.randomUUID();

        CreateApprovalRequest req = CreateApprovalRequest.builder()
                .requestType("DISCOUNT")
                .amount(new BigDecimal("150.00"))
                .details("Customer requests 15% discount on living room set")
                .idempotencyKey(idempotencyKey)
                .build();

        // 1. Create request
        String createResp = mockMvc.perform(post("/api/v1/approvals")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        ApprovalResponse created = objectMapper.readValue(createResp, ApprovalResponse.class);
        approvalId = created.getId();
        assertThat(created.getStatus()).isEqualTo("PENDING");
        assertThat(created.getAmount()).isEqualByComparingTo("150.00");

        // 2. Test idempotency
        String idemResp = mockMvc.perform(post("/api/v1/approvals")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        ApprovalResponse idemObj = objectMapper.readValue(idemResp, ApprovalResponse.class);
        assertThat(idemObj.getId()).isEqualTo(approvalId);

        // 3. Summary count
        mockMvc.perform(get("/api/v1/approvals/summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingCount").isNumber());

        // 4. Approve request
        String approveResp = mockMvc.perform(post("/api/v1/approvals/" + approvalId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        ApprovalResponse approved = objectMapper.readValue(approveResp, ApprovalResponse.class);
        assertThat(approved.getStatus()).isEqualTo("APPROVED");

        // 5. Idempotent approval
        mockMvc.perform(post("/api/v1/approvals/" + approvalId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    @Order(6)
    void step6_incrementalSyncChanges() throws Exception {
        String resp = mockMvc.perform(get("/api/v1/sync/changes?page=0&size=20")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = objectMapper.readTree(resp);
        assertThat(root.has("products")).isTrue();
        assertThat(root.has("stocks")).isTrue();
        assertThat(root.has("customers")).isTrue();
        assertThat(root.has("sales")).isTrue();
        assertThat(root.has("installments")).isTrue();
        assertThat(root.has("payments")).isTrue();
        assertThat(root.has("deletions")).isTrue();
    }
}
