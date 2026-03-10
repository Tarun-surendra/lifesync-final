"use client";
// src/app/tasks/page.tsx
import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "react-query";
import { tasksApi } from "@/lib/api";
import { AppShell } from "@/components/layout/AppShell";
import { EmptyState, LoadingSpinner, Modal } from "@/components/ui";
import type { Task, TaskStatus } from "@/types";
import clsx from "clsx";

const STATUS_COLORS: Record<TaskStatus, string> = {
  TODO:        "text-slate-400 border-slate-700",
  IN_PROGRESS: "text-blue-400 border-blue-800",
  COMPLETED:   "text-green-400 border-green-800",
  OVERDUE:     "text-red-400 border-red-800",
  CANCELLED:   "text-slate-600 border-slate-800",
};

export default function TasksPage() {
  const qc = useQueryClient();
  const [showModal, setShowModal] = useState(false);
  const [newTitle, setNewTitle]   = useState("");
  const [newDue, setNewDue]       = useState("");

  const { data: tasks = [], isLoading } = useQuery("tasks", tasksApi.list);

  const createMutation = useMutation(tasksApi.create, {
    onSuccess: () => {
      qc.invalidateQueries("tasks");
      setShowModal(false);
      setNewTitle("");
      setNewDue("");
    }
  });

  const updateMutation = useMutation(
    ({ id, status }: { id: string; status: TaskStatus }) =>
      tasksApi.update(id, { status }),
    { onSuccess: () => qc.invalidateQueries("tasks") }
  );

  const deleteMutation = useMutation(tasksApi.delete, {
    onSuccess: () => qc.invalidateQueries("tasks")
  });

  const todo       = tasks.filter(t => t.status === "TODO" || t.status === "IN_PROGRESS");
  const completed  = tasks.filter(t => t.status === "COMPLETED");
  const overdue    = tasks.filter(t => t.overdue);

  return (
    <AppShell>
      <div className="flex items-center justify-between mb-6">
        <h1 className="text-2xl font-bold">✅ Tasks</h1>
        <button onClick={() => setShowModal(true)} className="btn-primary">
          + New Task
        </button>
      </div>

      {isLoading && <LoadingSpinner />}

      {!isLoading && tasks.length === 0 && (
        <EmptyState icon="✅" title="No tasks yet"
                    description="Create your first task to start tracking productivity."
                    action={<button onClick={() => setShowModal(true)} className="btn-primary">Create Task</button>} />
      )}

      {/* Overdue */}
      {overdue.length > 0 && (
        <Section title={`⚠️ Overdue (${overdue.length})`}>
          {overdue.map(t => <TaskRow key={t.id} task={t} onUpdate={updateMutation.mutate} onDelete={deleteMutation.mutate} />)}
        </Section>
      )}

      {/* Active */}
      {todo.length > 0 && (
        <Section title={`📋 Active (${todo.length})`}>
          {todo.map(t => <TaskRow key={t.id} task={t} onUpdate={updateMutation.mutate} onDelete={deleteMutation.mutate} />)}
        </Section>
      )}

      {/* Completed */}
      {completed.length > 0 && (
        <Section title={`✅ Completed (${completed.length})`}>
          {completed.map(t => <TaskRow key={t.id} task={t} onUpdate={updateMutation.mutate} onDelete={deleteMutation.mutate} />)}
        </Section>
      )}

      {/* Modal */}
      <Modal open={showModal} onClose={() => setShowModal(false)} title="New Task">
        <div className="space-y-4">
          <div>
            <label className="label">Task title</label>
            <input className="input" placeholder="What needs to be done?"
                   value={newTitle} onChange={e => setNewTitle(e.target.value)} />
          </div>
          <div>
            <label className="label">Due date (optional)</label>
            <input className="input" type="datetime-local"
                   value={newDue} onChange={e => setNewDue(e.target.value)} />
          </div>
          <button
            onClick={() => createMutation.mutate({ title: newTitle, dueDate: newDue || undefined })}
            disabled={!newTitle || createMutation.isLoading}
            className="btn-primary w-full py-3">
            {createMutation.isLoading ? "Creating…" : "Create Task"}
          </button>
        </div>
      </Modal>
    </AppShell>
  );
}

function Section({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <div className="mb-6">
      <h2 className="text-sm font-semibold text-slate-400 uppercase tracking-wider mb-3">{title}</h2>
      <div className="space-y-2">{children}</div>
    </div>
  );
}

function TaskRow({ task, onUpdate, onDelete }: {
  task: Task;
  onUpdate: (args: { id: string; status: TaskStatus }) => void;
  onDelete: (id: string) => void;
}) {
  return (
    <div className={clsx("card flex items-center gap-3 py-3",
                          task.status === "COMPLETED" && "opacity-60")}>
      <input type="checkbox"
             className="w-4 h-4 accent-indigo-500 cursor-pointer"
             checked={task.status === "COMPLETED"}
             onChange={() => onUpdate({ id: task.id,
               status: task.status === "COMPLETED" ? "TODO" : "COMPLETED" })} />
      <div className="flex-1">
        <p className={clsx("font-medium text-sm",
                           task.status === "COMPLETED" && "line-through text-slate-500")}>
          {task.title}
        </p>
        {task.dueDate && (
          <p className="text-xs text-slate-500 mt-0.5">
            Due: {new Date(task.dueDate).toLocaleDateString()}
          </p>
        )}
      </div>
      <span className={clsx("text-xs px-2 py-0.5 rounded-full border", STATUS_COLORS[task.status])}>
        {task.status}
      </span>
      <button onClick={() => onDelete(task.id)}
              className="text-slate-600 hover:text-red-400 transition-colors text-sm">✕</button>
    </div>
  );
}
