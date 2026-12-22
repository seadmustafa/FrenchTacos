package al.frenchtacos.loyalty.session;

import java.util.UUID;

/** @param registerId arka ku punon stafi; {@code null} për klientin dhe pronarin */
public record SessionPrincipal(SessionKind kind, UUID subjectId, UUID registerId) {
}
