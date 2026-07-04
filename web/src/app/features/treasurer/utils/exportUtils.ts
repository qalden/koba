export interface CSVExportData {
  headers: string[];
  rows: (string | number)[][];
  filename: string;
}

export const generateCSV = (data: CSVExportData): string => {
  const { headers, rows } = data;

  // Escape CSV values
  const escapeCSV = (val: string | number): string => {
    const str = String(val);
    if (str.includes(',') || str.includes('"') || str.includes('\n')) {
      return `"${str.replace(/"/g, '""')}"`;
    }
    return str;
  };

  // Build CSV content
  const headerRow = headers.map(escapeCSV).join(',');
  const dataRows = rows.map(row => row.map(escapeCSV).join(',')).join('\n');

  return `${headerRow}\n${dataRows}`;
};

export const downloadCSV = (csvContent: string, filename: string): void => {
  const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
  const link = document.createElement('a');
  const url = URL.createObjectURL(blob);

  link.setAttribute('href', url);
  link.setAttribute('download', filename);
  link.style.visibility = 'hidden';

  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
};

export const exportFunnelToCSV = (data: any): void => {
  const csvData: CSVExportData = {
    headers: ['Metric', 'Count', 'Amount (TZS)'],
    rows: [
      ['Requested', data.requestedCount, data.requestedAmount],
      ['Approved', data.approvedCount, data.approvedAmount],
      ['Disbursed', data.disbursedCount, data.disbursedAmount],
      ['Pending Approval', data.pendingApprovalCount, data.pendingApprovalAmount],
    ],
    filename: `funnel-${new Date().toISOString().split('T')[0]}.csv`,
  };
  const csv = generateCSV(csvData);
  downloadCSV(csv, csvData.filename);
};

export const exportArrearsToCSV = (data: any): void => {
  const csvData: CSVExportData = {
    headers: ['Member', 'Overdue Loans', 'Amount (TZS)', 'Days Overdue', 'Last Activity'],
    rows: data.memberArrears.map((m: any) => [
      m.memberName,
      m.overdueLoansCount,
      m.overdueAmount,
      m.daysOverdue,
      m.lastActivityDate,
    ]),
    filename: `arrears-${new Date().toISOString().split('T')[0]}.csv`,
  };
  const csv = generateCSV(csvData);
  downloadCSV(csv, csvData.filename);
};

export const exportAttributionToCSV = (data: any): void => {
  const csvData: CSVExportData = {
    headers: ['Member', 'Contributed', 'Borrowed', 'Repaid', 'Interest', 'Penalties', 'Balance'],
    rows: data.memberAttributions.map((m: any) => [
      m.memberName,
      m.totalContributed,
      m.totalBorrowed,
      m.totalRepaid,
      m.interestEarned,
      m.penaltiesPaid,
      m.currentBalance,
    ]),
    filename: `attribution-${new Date().toISOString().split('T')[0]}.csv`,
  };
  const csv = generateCSV(csvData);
  downloadCSV(csv, csvData.filename);
};

export const exportProjectionToCSV = (data: any): void => {
  const csvData: CSVExportData = {
    headers: ['Member', 'Contribution %', 'Total Contributed', 'Projected Share'],
    rows: data.memberProjections.map((m: any) => [
      m.memberName,
      m.contributionPercentage.toFixed(1),
      m.totalContributed,
      m.projectedShare,
    ]),
    filename: `projection-${new Date().toISOString().split('T')[0]}.csv`,
  };
  const csv = generateCSV(csvData);
  downloadCSV(csv, csvData.filename);
};
