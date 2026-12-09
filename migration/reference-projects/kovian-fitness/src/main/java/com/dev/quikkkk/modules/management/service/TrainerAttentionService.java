package com.dev.quikkkk.modules.management.service;

import com.dev.quikkkk.modules.assessment.entity.FitnessAssessment;
import com.dev.quikkkk.modules.assessment.repository.FitnessAssessmentRepository;
import com.dev.quikkkk.modules.membership.entity.Membership;
import com.dev.quikkkk.modules.membership.entity.Payment;
import com.dev.quikkkk.modules.membership.enums.MembershipStatus;
import com.dev.quikkkk.modules.membership.enums.PaymentStatus;
import com.dev.quikkkk.modules.membership.repository.IMembershipRepository;
import com.dev.quikkkk.modules.membership.repository.IPaymentRepository;
import com.dev.quikkkk.modules.user.entity.ClientProfile;
import com.dev.quikkkk.core.utils.SecurityUtils;
import com.dev.quikkkk.modules.user.repository.IClientProfileRepository;
import com.dev.quikkkk.modules.workout.entity.WorkoutFeedback;
import com.dev.quikkkk.modules.workout.repository.IAttendanceRepository;
import com.dev.quikkkk.modules.workout.repository.IWorkoutFeedbackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class TrainerAttentionService {
 private final IClientProfileRepository clients;
 private final IAttendanceRepository attendance;
 private final IMembershipRepository memberships;
 private final IPaymentRepository payments;
 private final IWorkoutFeedbackRepository feedbacks;
 private final FitnessAssessmentRepository assessments;

 @Transactional(readOnly=true)
 public AttentionResponse getAttention(String trainerUserId){
  List<String> ids=SecurityUtils.isAdmin() ? clients.findAllActiveIds() : clients.findActiveIdsByTrainerUserId(trainerUserId);
  List<ClientProfile> profiles=clients.findAllById(ids);
  LocalDateTime now=LocalDateTime.now(), inactivity=now.minusDays(14), assessmentCutoff=now.minusDays(90);
  List<AttentionItem> items=new ArrayList<>();
  for(ClientProfile c:profiles){
   String name=(c.getFirstname()==null?"":c.getFirstname())+" "+(c.getLastname()==null?"":c.getLastname());
   name=name.trim();
   LocalDateTime last=attendance.findLastVisitByClient(c.getId());
   Membership active=memberships.findMembershipByClientIdAndStatus(c.getId(),MembershipStatus.ACTIVE).orElse(null);
   if(last==null || last.isBefore(inactivity)) items.add(item(c,name,"INACTIVE","Alta",last==null?"Aluno sem histórico de presença":"Sem treino há "+Duration.between(last,now).toDays()+" dias", "Acompanhar aluno"));
   if(active==null) items.add(item(c,name,"MEMBERSHIP","Alta","Aluno sem plano ativo","Ver plano"));
   else if(active.getEndDate()!=null && !active.getEndDate().isAfter(now.plusDays(7))) items.add(item(c,name,"MEMBERSHIP","Média","Plano termina em até 7 dias","Renovação"));
   List<Payment> ps=payments.findPaymentsByClientId(c.getId(),PageRequest.of(0,5)).getContent();
   long pending=ps.stream().filter(p->p.getStatus()==PaymentStatus.PENDING).count();
   if(pending>0) items.add(item(c,name,"PAYMENT","Alta",pending+" pagamento(s) pendente(s)","Cobrar pagamento"));
   List<WorkoutFeedback> fs=feedbacks.findByClientIdOrderByCreatedDateDescIdDesc(c.getId(),PageRequest.of(0,3)).getContent();
   if(fs.stream().anyMatch(f->f.getRating()<=2)) items.add(item(c,name,"FEEDBACK","Alta","Feedback recente indica baixa satisfação ou dificuldade","Revisar feedback"));
   Optional<FitnessAssessment> latest=assessments.findFirstByClientIdOrderByAssessmentDateDescIdDesc(c.getId());
   if(latest.isEmpty() || latest.get().getAssessmentDate().isBefore(assessmentCutoff)) items.add(item(c,name,"ASSESSMENT","Média",latest.isEmpty()?"Sem avaliação física registrada":"Avaliação física há mais de 90 dias","Agendar avaliação"));
  }
  items.sort(Comparator.comparingInt((AttentionItem x)->priority(x.priority())).thenComparing(AttentionItem::clientName));
  Map<String,Long> counts=new LinkedHashMap<>(); for(AttentionItem i:items) counts.merge(i.type(),1L,Long::sum);
  return new AttentionResponse(items,counts,profiles.size());
 }
 private AttentionItem item(ClientProfile c,String name,String type,String priority,String detail,String action){return new AttentionItem(UUID.randomUUID().toString(),c.getId(),name,type,priority,detail,action);}
 private int priority(String p){return "Alta".equals(p)?0:"Média".equals(p)?1:2;}
 public record AttentionResponse(List<AttentionItem> items,Map<String,Long> counts,int activeStudents){}
 public record AttentionItem(String id,String clientId,String clientName,String type,String priority,String detail,String action){}
}