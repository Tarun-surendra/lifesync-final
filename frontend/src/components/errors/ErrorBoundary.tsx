"use client";
// src/components/errors/ErrorBoundary.tsx
import React, { Component, ErrorInfo, ReactNode, useCallback, useState } from "react";

interface Props {
  children:     ReactNode;
  fallback?:    ReactNode;
  onError?:     (error: Error, info: ErrorInfo) => void;
  resetKeys?:   unknown[];
  showDetails?: boolean;
}

interface State { hasError: boolean; error: Error | null; info: ErrorInfo | null; }

export class ErrorBoundary extends Component<Props, State> {
  state: State = { hasError: false, error: null, info: null };

  static getDerivedStateFromError(error: Error): Partial<State> {
    return { hasError: true, error };
  }

  componentDidCatch(error: Error, info: ErrorInfo) {
    this.setState({ info });
    this.props.onError?.(error, info);
    if (process.env.NODE_ENV === "production") {
      console.error("[ErrorBoundary]", error.message);
    }
  }

  componentDidUpdate(prev: Props) {
    if (this.state.hasError && this.props.resetKeys && prev.resetKeys) {
      if (!shallowEqualArrays(this.props.resetKeys, prev.resetKeys)) {
        this.setState({ hasError: false, error: null, info: null });
      }
    }
  }

  reset = () => this.setState({ hasError: false, error: null, info: null });

  render() {
    if (!this.state.hasError) return this.props.children;
    if (this.props.fallback)  return this.props.fallback;
    return (
      <ErrorFallback
        error={this.state.error}
        info={this.state.info}
        onReset={this.reset}
        showDetails={this.props.showDetails ?? process.env.NODE_ENV !== "production"}
      />
    );
  }
}

// ── Default fallback UI ───────────────────────────────────────────────────────

function ErrorFallback({ error, info, onReset, showDetails }: {
  error: Error | null; info: ErrorInfo | null;
  onReset: () => void; showDetails: boolean;
}) {
  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col items-center justify-center p-8">
      <div className="text-5xl mb-4">⚡</div>
      <h1 className="text-2xl font-bold mb-2">Something went wrong</h1>
      <p className="text-slate-400 text-center max-w-md mb-8">
        LifeSync encountered an unexpected error. Your data is safe.
      </p>
      <div className="flex gap-3 flex-wrap justify-center mb-8">
        <button onClick={onReset} className="btn-primary">Try again</button>
        <button onClick={() => window.location.reload()} className="btn-ghost">Reload page</button>
        <a href="/dashboard" className="btn-ghost">Go to dashboard</a>
      </div>
      {showDetails && error && (
        <details className="max-w-2xl w-full bg-slate-900 rounded-xl border border-slate-800 p-4">
          <summary className="cursor-pointer text-red-400 font-semibold mb-2">
            Error details (dev only)
          </summary>
          <p className="text-red-300 font-mono text-sm mb-3">
            <strong>{error.name}:</strong> {error.message}
          </p>
          {error.stack && (
            <pre className="text-slate-400 text-xs overflow-x-auto whitespace-pre-wrap break-words">
              {error.stack}
            </pre>
          )}
          {info?.componentStack && (
            <>
              <p className="text-amber-400 font-semibold mt-3 mb-1">Component Stack:</p>
              <pre className="text-slate-400 text-xs overflow-x-auto whitespace-pre-wrap">
                {info.componentStack}
              </pre>
            </>
          )}
        </details>
      )}
    </div>
  );
}

// ── Specialised boundaries ────────────────────────────────────────────────────

export function CardErrorBoundary({ children }: { children: ReactNode }) {
  return (
    <ErrorBoundary
      fallback={
        <div className="card flex flex-col items-center justify-center py-8 text-slate-500 gap-2">
          <span className="text-2xl">⚠️</span>
          <span className="text-sm">Unable to load this section</span>
        </div>
      }
    >
      {children}
    </ErrorBoundary>
  );
}

export function RouteErrorBoundary({ children }: { children: ReactNode }) {
  return <ErrorBoundary>{children}</ErrorBoundary>;
}

// ── Hook ──────────────────────────────────────────────────────────────────────

export function useErrorBoundary() {
  const [state, setState] = useState<{ error: Error | null }>({ error: null });
  if (state.error) throw state.error;
  const captureError = useCallback((error: Error) => setState({ error }), []);
  return { captureError };
}

// ── HOC ───────────────────────────────────────────────────────────────────────

export function withErrorBoundary<P extends object>(
  Component: React.ComponentType<P>,
  props?: Omit<Props, "children">
): React.FC<P> {
  const Wrapped: React.FC<P> = (p) => (
    <ErrorBoundary {...props}><Component {...p} /></ErrorBoundary>
  );
  Wrapped.displayName = `withErrorBoundary(${Component.displayName || Component.name})`;
  return Wrapped;
}

function shallowEqualArrays(a: unknown[], b: unknown[]) {
  return a.length === b.length && a.every((v, i) => v === b[i]);
}

export default ErrorBoundary;
