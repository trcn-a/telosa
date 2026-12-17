export interface GoalConflict { taskId: string; title: string; taskDueDate: string; goalDueDate: string; imported: boolean }
export interface Goal {
    id: string; subjectId: string; title: string; description: string; dueDate: string | null;
    archived: boolean; totalTasks: number; doneTasks: number; progressPercent: number; achieved: boolean;
    unallocatedMinutes: number; conflicts: GoalConflict[];
}
export interface GoalInput { title: string; description: string; dueDate: string | null }
export interface GoalEditor { id?: string; subjectId: string; input: GoalInput }
export type AlignMode = 'TASKS_TO_GOAL' | 'GOAL_TO_TASKS';
