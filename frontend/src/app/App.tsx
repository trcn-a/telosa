import { PlannerPage } from '../pages/planner/PlannerPage';
import { AccountGate } from '../features/account/components/AccountGate';
import { OfflineBanner } from '../shared/ui/OfflineBanner';
export default function App() { return <><OfflineBanner /><AccountGate><PlannerPage /></AccountGate></>; }
