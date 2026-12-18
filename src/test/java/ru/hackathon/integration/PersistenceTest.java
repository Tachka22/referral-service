package ru.hackathon.integration;

import org.junit.jupiter.api.Test;
import ru.hackathon.model.RequestStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static ru.hackathon.integration.FriendRequestApiTest.INCOMING;
import static ru.hackathon.integration.FriendRequestApiTest.JSON;
import static ru.hackathon.integration.FriendRequestApiTest.OUTGOING;
import static ru.hackathon.integration.FriendRequestApiTest.U1;
import static ru.hackathon.integration.FriendRequestApiTest.U2;
import static ru.hackathon.integration.FriendRequestApiTest.U3;

class PersistenceTest {
    @Test
    void preservesRequestsAndIdsAfterApplicationRestart() throws Exception {
        try (var application = new FriendRequestApiTest.TestApplication()) {
            var sent = JSON.readTree(application.send(U1, U2).body());
            application.insertRequest(U1, U3, RequestStatus.REJECTED);
            var beforeIncoming = application.get(U2, INCOMING);
            var beforeOutgoing = application.get(U1, OUTGOING);

            application.restart();

            assertEquals(beforeIncoming, application.get(U2, INCOMING));
            assertEquals(beforeOutgoing, application.get(U1, OUTGOING));
            assertEquals(sent, JSON.readTree(application.send(U1, U2).body()));
            assertEquals(2, application.count("SELECT count(*) FROM friend_requests"));
        }
    }
}
