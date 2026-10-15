package com.kovian.api.customers;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;
@ExtendWith(MockitoExtension.class)
class CustomerControllerTest {
 @Mock JdbcTemplate jdbc; @Mock TenantAccessService tenantAccess; private CustomerController controller;
 private final UUID tenantId=UUID.fromString("00000000-0000-0000-0000-000000000511");
 private final UUID membershipId=UUID.fromString("00000000-0000-0000-0000-000000000522");
 @BeforeEach void setUp(){controller=new CustomerController(jdbc,tenantAccess);}
 @Test void staffCanCreateNormalizedCustomerAndAuditWithinResolvedTenant(){
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","STAFF",membershipId));
  var response=controller.create(null,"atelier-demo",new CustomerController.CreateCustomerRequest("  Ana Lima "," ana@example.com "," 123 ","  nota "));
  assertEquals("Ana Lima",response.fullName()); assertEquals("ana@example.com",response.email()); assertEquals("123",response.phone()); assertEquals("nota",response.notes()); assertEquals("LEAD",response.status());
  verify(jdbc).update(any(String.class),any(UUID.class),eq(tenantId),eq("Ana Lima"),eq("ana@example.com"),eq("123"),eq("nota"));
  verify(jdbc).update(any(String.class),eq(tenantId),eq(membershipId),any(UUID.class));
 }
 @Test void unauthorizedRoleCannotCreateCustomerOrTouchDatabase(){
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","VIEWER",membershipId));
  ResponseStatusException error=assertThrows(ResponseStatusException.class,()->controller.create(null,"atelier-demo",new CustomerController.CreateCustomerRequest("Ana",null,null,null)));
  assertEquals(403,error.getStatusCode().value()); verifyNoInteractions(jdbc);
 }
 @Test void updateCannotMutateCustomerOutsideResolvedTenant(){
  UUID otherCustomer=UUID.fromString("00000000-0000-0000-0000-000000000599");
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","MANAGER",membershipId));
  when(jdbc.update(any(String.class),any(Object[].class))).thenReturn(0);
  ResponseStatusException error=assertThrows(ResponseStatusException.class,()->controller.update(null,"atelier-demo",otherCustomer,
   new CustomerController.UpdateCustomerRequest("Ana",null,null,"ACTIVE",null)));
  assertEquals(404,error.getStatusCode().value());
  verify(jdbc,never()).queryForObject(any(String.class),any(org.springframework.jdbc.core.RowMapper.class),any(Object[].class));
 }

 @Test void customerSearchRejectsExcessiveOffsetBeforeQuerying(){
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","STAFF",membershipId));
  ResponseStatusException error=assertThrows(ResponseStatusException.class,()->controller.listFiltered(null,"atelier-demo",null,null,20,10001));
  assertEquals(400,error.getStatusCode().value()); verifyNoInteractions(jdbc);
 }
 @Test void customerSearchRejectsOverlongQueryBeforeQuerying(){
  when(tenantAccess.resolveActiveMembership(any(),eq("atelier-demo"))).thenReturn(new TenantMembership(tenantId,"atelier-demo","STAFF",membershipId));
  ResponseStatusException error=assertThrows(ResponseStatusException.class,()->controller.listFiltered(null,"atelier-demo","x".repeat(161),null,20,0));
  assertEquals(400,error.getStatusCode().value()); verifyNoInteractions(jdbc);
 }
}
