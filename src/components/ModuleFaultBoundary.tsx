import React from "react";
import { AlertTriangle, RefreshCw, RotateCcw } from "lucide-react";

interface ModuleFaultBoundaryProps {
  moduleName: string;
  onFastRestartBridge?: () => void;
  children: React.ReactNode;
}

interface ModuleFaultBoundaryState {
  hasError: boolean;
  errorMessage: string;
  recoveryEpoch: number;
}

export class ModuleFaultBoundary extends React.Component<
  ModuleFaultBoundaryProps,
  ModuleFaultBoundaryState
> {
  constructor(props: ModuleFaultBoundaryProps) {
    super(props);
    this.state = {
      hasError: false,
      errorMessage: "",
      recoveryEpoch: 0
    };
  }

  static getDerivedStateFromError(error: Error): Partial<ModuleFaultBoundaryState> {
    return {
      hasError: true,
      errorMessage: error.message || "Unexpected module runtime error"
    };
  }

  componentDidCatch(error: Error): void {
    console.warn(`[ApkKiln ModuleFaultBoundary:${this.props.moduleName}] Isolated error:`, error);
  }

  handleRestartModule = (): void => {
    this.setState((prev) => ({
      hasError: false,
      errorMessage: "",
      recoveryEpoch: prev.recoveryEpoch + 1
    }));
  };

  render(): React.ReactNode {
    if (this.state.hasError) {
      return (
        <div
          className="m-4 rounded-2xl border border-[#2B3248] bg-[#151A28] p-6"
          role="alert"
          data-testid={`fault-boundary-${this.props.moduleName}`}
        >
          <div className="flex items-start gap-3">
            <div className="rounded-xl bg-[#802908]/40 p-2.5 text-[#FFB59D]">
              <AlertTriangle className="h-5 w-5" />
            </div>
            <div className="min-w-0 flex-1">
              <h3 className="font-display text-base font-bold text-[#E3E6F2]">
                {this.props.moduleName} recovered from an isolated error
              </h3>
              <p className="mt-1 text-sm text-[#A9B2CC]">
                Fault isolation prevented this error from crashing the rest of ApkKiln Studio.
              </p>
              <pre className="mt-3 overflow-x-auto rounded-xl border border-[#2B3248] bg-[#0A0D14] p-3 font-mono text-xs text-[#FFB59D]">
                {this.state.errorMessage}
              </pre>
              <div className="mt-4 flex flex-wrap gap-2.5">
                <button
                  type="button"
                  onClick={this.handleRestartModule}
                  className="inline-flex items-center gap-2 whitespace-nowrap shrink-0 rounded-xl bg-[#283F8C] px-4 py-2 text-xs font-semibold text-[#DBE2FF] transition hover:bg-[#3450AD]"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  Restart Module
                </button>
                {this.props.onFastRestartBridge && (
                  <button
                    type="button"
                    onClick={() => {
                      this.props.onFastRestartBridge?.();
                      this.handleRestartModule();
                    }}
                    className="inline-flex items-center gap-2 whitespace-nowrap shrink-0 rounded-xl border border-[#2B3248] bg-[#1B2132] px-4 py-2 text-xs font-semibold text-[#E3E6F2] transition hover:bg-[#232A3E]"
                  >
                    <RefreshCw className="h-3.5 w-3.5" />
                    Fast Restart Bridge
                  </button>
                )}
              </div>
            </div>
          </div>
        </div>
      );
    }

    return <React.Fragment key={this.state.recoveryEpoch}>{this.props.children}</React.Fragment>;
  }
}
