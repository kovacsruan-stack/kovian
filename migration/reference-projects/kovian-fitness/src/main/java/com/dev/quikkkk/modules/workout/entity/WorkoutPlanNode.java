package com.dev.quikkkk.modules.workout.entity;

import com.dev.quikkkk.core.entity.BaseEntity;
import com.dev.quikkkk.modules.workout.enums.WorkoutPlanNodeType;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workout_plan_nodes", indexes = {
        @Index(name = "idx_wpn_plan_type_order", columnList = "workout_plan_id,node_type,order_index"),
        @Index(name = "idx_wpn_parent_order", columnList = "parent_id,order_index")
})
public class WorkoutPlanNode extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "workout_plan_id", nullable = false)
    private WorkoutPlan workoutPlan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private WorkoutPlanNode parent;

    @OneToMany(mappedBy = "parent")
    @OrderBy("orderIndex ASC")
    private List<WorkoutPlanNode> children = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "node_type", nullable = false, length = 20)
    private WorkoutPlanNodeType nodeType;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "order_index", nullable = false)
    private Integer orderIndex;

    @Column(name = "week_number")
    private Integer weekNumber;

    @Column(name = "session_number")
    private Integer sessionNumber;

    public WorkoutPlanNode() { super(); }

    public WorkoutPlan getWorkoutPlan() { return workoutPlan; }
    public void setWorkoutPlan(WorkoutPlan workoutPlan) { this.workoutPlan = workoutPlan; }
    public WorkoutPlanNode getParent() { return parent; }
    public void setParent(WorkoutPlanNode parent) { this.parent = parent; }
    public List<WorkoutPlanNode> getChildren() { return children; }
    public void setChildren(List<WorkoutPlanNode> children) { this.children = children; }
    public WorkoutPlanNodeType getNodeType() { return nodeType; }
    public void setNodeType(WorkoutPlanNodeType nodeType) { this.nodeType = nodeType; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getOrderIndex() { return orderIndex; }
    public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
    public Integer getWeekNumber() { return weekNumber; }
    public void setWeekNumber(Integer weekNumber) { this.weekNumber = weekNumber; }
    public Integer getSessionNumber() { return sessionNumber; }
    public void setSessionNumber(Integer sessionNumber) { this.sessionNumber = sessionNumber; }
}
