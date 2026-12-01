const path = require('path');
const HtmlWebpackPlugin = require('html-webpack-plugin');

module.exports = {
  entry: path.resolve(__dirname, 'src/index.jsx'),
  output: {
    path: path.resolve(__dirname, 'dist'),
    filename: 'assets/[name].[contenthash].js',
    clean: true,
    publicPath: '/',
  },
  resolve: { extensions: ['.js', '.jsx'] },
  module: {
    rules: [
      {
        test: /\.jsx?$/,
        exclude: /node_modules/,
        use: {
          loader: 'babel-loader',
          options: { presets: ['@babel/preset-env', ['@babel/preset-react', { runtime: 'automatic' }]] },
        },
      },
      { test: /\.css$/, use: ['style-loader', 'css-loader'] },
      { test: /\.less$/, use: ['style-loader', 'css-loader', 'less-loader'] },
    ],
  },
  plugins: [
    new HtmlWebpackPlugin({ template: path.resolve(__dirname, 'public/index.html') }),
  ],
  devServer: {
    port: 3000,
    client: {
      overlay: {
        // Ant Design's responsive table can emit this harmless warning during
        // its first layout pass. Keep other runtime errors visible.
        runtimeErrors: (error) => error.message !== 'ResizeObserver loop completed with undelivered notifications.',
      },
    },
    historyApiFallback: true,
    static: { directory: path.resolve(__dirname, 'public') },
    proxy: [{ context: ['/api'], target: process.env.FEIKONG_BACKEND || 'http://localhost:8080', changeOrigin: true }],
  },
};
