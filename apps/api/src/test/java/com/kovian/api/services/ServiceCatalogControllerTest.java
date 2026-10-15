package com.kovian.api.services;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.List; import java.util.UUID;
import org.junit.jupiter.api.BeforeEach; import org.junit.jupiter.api.Test; import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock; import org.mockito.junit.jupiter.MockitoExtension; import org.springframework.jdbc.core.JdbcTemplate; import org.springframework.web.server.ResponseStatusException;
@ExtendWith(MockitoExtension.class)
class ServiceCatalogControllerTest {
 @Mock JdbcTemplate jdbc; @Mock TenantAccessService tenantAccess; private ServiceCatalogController controller;
 private final UUID tenantId=UUID.fromString("00000000-0000-0000-0000-000000000611"); private final UUID membershipId=UUID.fromString("00000000-0000-0000-0000-000000000622");
 @BeforeEach void setUp(){controller=new ServiceCatalogController(jdbc,tenantAccess);}
 @Test void staffCatalogQueryHidesInactiveServices(){
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","STAFF",membershipId));
  when(jdbc.query(any(String.class),any(org.springframework.jdbc.core.RowMapper.class),any(Object[].class))).thenReturn(List.of());
  assertEquals(0,controller.list(null,"atelier-demo").size()); verify(jdbc).query(any(String.class),any(org.springframework.jdbc.core.RowMapper.class),any(Object[].class));
 }
 @Test void managerCatalogQueryCanIncludeInactiveServicesForReactivation(){
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","MANAGER",membershipId));
  when(jdbc.query(any(String.class),any(org.springframework.jdbc.core.RowMapper.class),any(Object[].class))).thenReturn(List.of());
  assertEquals(0,controller.list(null,"atelier-demo").size()); verify(jdbc).query(any(String.class),any(org.springframework.jdbc.core.RowMapper.class),any(Object[].class));
 }
 @Test void staffCannotCreateServicesOrTouchDatabase(){
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","STAFF",membershipId));
  ResponseStatusException error=assertThrows(ResponseStatusException.class,()->controller.create(null,"atelier-demo",new ServiceCatalogController.CreateServiceRequest("Avaliação",null,30,new java.math.BigDecimal("25.00"),"BRL")));
  assertEquals(403,error.getStatusCode().value()); verifyNoInteractions(jdbc);
 }
 @Test void updateCannotMutateServiceOutsideResolvedTenant(){
  UUID otherService=UUID.fromString("00000000-0000-0000-0000-000000000699");
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","MANAGER",membershipId));
  when(jdbc.update(any(String.class),any(Object[].class))).thenReturn(0);
  ResponseStatusException error=assertThrows(ResponseStatusException.class,()->controller.update(null,"atelier-demo",otherService,
   new ServiceCatalogController.UpdateServiceRequest("Avaliação",null,30,new java.math.BigDecimal("25.00"),"BRL",true)));
  assertEquals(404,error.getStatusCode().value());
  verify(jdbc,never()).queryForObject(any(String.class),any(org.springframework.jdbc.core.RowMapper.class),any(Object[].class));
 }
}
