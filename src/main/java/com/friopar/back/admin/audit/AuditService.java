package com.friopar.back.admin.audit;

import com.friopar.back.admin.AdminUser;
import com.friopar.back.product.Product;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<AuditEntryDto> recentEntries(int limit) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        List<AuditEntryDto> all = new ArrayList<>();
        all.addAll(queryEntity(reader, AdminUser.class, "Administrador", AdminUser::getEmail));
        all.addAll(queryEntity(reader, Product.class, "Produto", Product::getId));
        all.sort(Comparator.comparing(AuditEntryDto::timestamp).reversed());
        return all.size() > limit ? all.subList(0, limit) : all;
    }

    @SuppressWarnings("unchecked")
    private <T> List<AuditEntryDto> queryEntity(AuditReader reader, Class<T> type, String label, Function<T, String> idExtractor) {
        List<Object[]> results = reader.createQuery()
            .forRevisionsOfEntity(type, false, true)
            .getResultList();

        Map<String, List<Object[]>> byEntityId = new LinkedHashMap<>();
        for (Object[] row : results) {
            T entity = (T) row[0];
            byEntityId.computeIfAbsent(idExtractor.apply(entity), key -> new ArrayList<>()).add(row);
        }

        List<AuditEntryDto> entries = new ArrayList<>();
        for (List<Object[]> rows : byEntityId.values()) {
            rows.sort(Comparator.comparingInt(row -> ((AuditRevisionEntity) row[1]).getId()));
            Map<String, Object> previous = null;
            for (Object[] row : rows) {
                T entity = (T) row[0];
                AuditRevisionEntity revision = (AuditRevisionEntity) row[1];
                RevisionType revisionType = (RevisionType) row[2];
                Map<String, Object> current = EntityFieldSnapshot.capture(entity);

                Map<String, String> before;
                Map<String, String> after;
                if (revisionType == RevisionType.ADD) {
                    before = Map.of();
                    after = stringify(current);
                } else if (revisionType == RevisionType.DEL) {
                    before = stringify(previous != null ? previous : current);
                    after = Map.of();
                } else if (previous == null) {
                    // Sem revisão anterior conhecida (ex.: registro existia antes da auditoria ser
                    // ligada, ou foi inserido fora do JPA) — não dá pra saber o que mudou de fato.
                    before = Map.of();
                    after = stringify(current);
                } else {
                    Map<String, Object> changedBefore = new LinkedHashMap<>();
                    Map<String, Object> changedAfter = new LinkedHashMap<>();
                    for (Map.Entry<String, Object> entry : current.entrySet()) {
                        Object oldValue = previous.get(entry.getKey());
                        if (!Objects.equals(oldValue, entry.getValue())) {
                            changedBefore.put(entry.getKey(), oldValue);
                            changedAfter.put(entry.getKey(), entry.getValue());
                        }
                    }
                    before = stringify(changedBefore);
                    after = stringify(changedAfter);
                }

                entries.add(new AuditEntryDto(
                    label,
                    idExtractor.apply(entity),
                    revisionType.name(),
                    revision.getAdminEmail(),
                    Instant.ofEpochMilli(revision.getTimestamp()),
                    before,
                    after
                ));
                previous = current;
            }
        }
        return entries;
    }

    private Map<String, String> stringify(Map<String, Object> values) {
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            out.put(entry.getKey(), entry.getValue() == null ? null : String.valueOf(entry.getValue()));
        }
        return out;
    }
}
