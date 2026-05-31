package com.anemiaguard.patient.domain.child.spec;

import com.anemiaguard.patient.domain.child.Child;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChildSpecsTest {

    @Mock Root<Child> root;
    @Mock CriteriaQuery<?> query;
    @Mock CriteriaBuilder cb;
    @Mock Path<Object> pathFirstName;
    @Mock Path<Object> pathLastName;
    @Mock Path<Object> pathZone;
    @Mock Path<Object> pathPromotorId;
    @Mock Expression<String> lowerFirstName;
    @Mock Expression<String> lowerLastName;
    @Mock Expression<String> lowerZone;
    @Mock Predicate likePredicate;
    @Mock Predicate equalPredicate;
    @Mock Predicate orPredicate;
    @Mock Predicate andPredicate;

    @Captor ArgumentCaptor<String> stringCaptor;

    private void setupMocks() {
        lenient().when(root.get("firstName")).thenReturn(pathFirstName);
        lenient().when(root.get("lastName")).thenReturn(pathLastName);
        lenient().when(root.get("zone")).thenReturn(pathZone);
        lenient().when(root.get("promotorId")).thenReturn(pathPromotorId);
        lenient().when(cb.lower(any(Expression.class))).thenReturn(lowerFirstName, lowerLastName, lowerZone);
        lenient().when(cb.like(any(Expression.class), anyString())).thenReturn(likePredicate);
        lenient().when(cb.or(any(Predicate.class), any(Predicate.class))).thenReturn(orPredicate);
        lenient().when(cb.equal(any(), any())).thenReturn(equalPredicate);
        lenient().when(cb.and(any(Predicate[].class))).thenReturn(andPredicate);
    }

    @Test
    void todoNulo_retornaPredicadoSinFiltros() {
        setupMocks();
        Specification<Child> spec = ChildSpecs.search(null, null, null);

        Predicate result = spec.toPredicate(root, query, cb);

        assertThat(result).isNotNull();
        verify(cb, never()).like(any(), anyString());
        verify(cb).and(new Predicate[0]);
    }

    @Test
    void conNombre_agregaFiltroLikeEnFirstNameYLastName() {
        setupMocks();
        Specification<Child> spec = ChildSpecs.search("juan", null, null);

        spec.toPredicate(root, query, cb);

        verify(cb, times(2)).like(any(Expression.class), stringCaptor.capture());
        assertThat(stringCaptor.getAllValues()).containsExactly("%juan%", "%juan%");
        verify(cb).or(likePredicate, likePredicate);
    }

    @Test
    void nombreEnBlanco_noAgregaFiltroNombre() {
        setupMocks();
        Specification<Child> spec = ChildSpecs.search("   ", null, null);

        spec.toPredicate(root, query, cb);

        verify(cb, never()).like(any(), anyString());
    }

    @Test
    void conZona_agregaFiltroEqualZonaLowercase() {
        setupMocks();
        Specification<Child> spec = ChildSpecs.search(null, "Lima Norte", null);

        spec.toPredicate(root, query, cb);

        verify(cb).equal(any(Expression.class), stringCaptor.capture());
        assertThat(stringCaptor.getValue()).isEqualTo("lima norte");
    }

    @Test
    void conPromotorId_agregaFiltroEqualPromotorId() {
        setupMocks();
        UUID promotorId = UUID.randomUUID();
        Specification<Child> spec = ChildSpecs.search(null, null, promotorId);

        spec.toPredicate(root, query, cb);

        verify(cb).equal(pathPromotorId, promotorId);
    }

    @Test
    void todosCombinados_agregaLosTresFiltros() {
        setupMocks();
        UUID promotorId = UUID.randomUUID();
        Specification<Child> spec = ChildSpecs.search("ana", "callao", promotorId);

        spec.toPredicate(root, query, cb);

        verify(cb, times(2)).like(any(Expression.class), anyString());
        verify(cb).equal(pathPromotorId, promotorId);
    }
}
