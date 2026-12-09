package com.dev.quikkkk.modules.management.service;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;
class ProfessionalDomainEventPublisherTest {
 @Test void publishesCataloguedEvent(){var p=mock(ApplicationEventPublisher.class);var s=new ProfessionalDomainEventPublisher(p);var e=s.publish("FOLLOW_UP_CREATED","f","c","t",null,"MANUAL");assertThat(e.correlationId()).isNotBlank();verify(p).publishEvent(e);}
 @Test void rejectsUnknownEvent(){var p=mock(ApplicationEventPublisher.class);var s=new ProfessionalDomainEventPublisher(p);assertThatThrownBy(()->s.publish("UNKNOWN","r","c",null,null,null)).isInstanceOf(IllegalArgumentException.class);verifyNoInteractions(p);}
}